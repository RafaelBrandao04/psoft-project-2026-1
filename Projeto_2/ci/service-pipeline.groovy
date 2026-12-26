// Projeto_2/ci/service-pipeline.groovy
// Shared CI module for the P2 microservices (loaded by each services/<svc>/Jenkinsfile with `load`).
//
// Expects these environment variables from the Jenkinsfile:
//   SERVICE      service / image name (e.g. lms-books)
//   SERVICE_DIR  service folder inside the monorepo (e.g. Projeto_2/services/lms-books)
//
// Optional Jenkins global properties (Manage Jenkins -> System -> Environment variables):
//   REGISTRY                 container registry host            (default: ghcr.io)
//   REGISTRY_NAMESPACE       registry namespace, lowercase      (default: rafaelbrandao04)
//   REGISTRY_CREDENTIALS_ID  Username/password credential ID    (default: ghcr-credentials)
//   DOCKER_HOST              Docker engine endpoint, if not the default named pipe / socket
//   DOCKER_CLI_PLUGINS_DIR   folder with docker-buildx (needed when Docker Desktop is a per-user install)

// ---------------------------------------------------------------------------------------------
// Cross-platform helpers (the local Jenkins runs on Windows, the VMs on Linux)
// ---------------------------------------------------------------------------------------------

def run(String cmd) {
    if (isUnix()) {
        sh cmd
    } else {
        bat cmd
    }
}

// Runs a command and returns the last non-empty line of its output.
def runOut(String cmd) {
    def out = isUnix() ? sh(returnStdout: true, script: cmd) : bat(returnStdout: true, script: "@${cmd}")
    def lines = out.readLines().collect { it.trim() }.findAll { it }
    return lines ? lines[-1] : ''
}

def mvnw() {
    return isUnix() ? './mvnw' : 'mvnw.cmd'
}

// Collects the paths changed by the commits included in this build.
// @NonCPS because SCM changelog objects are not serializable.
@NonCPS
def changedPaths() {
    def paths = []
    for (changeSet in currentBuild.changeSets) {
        for (entry in changeSet.items) {
            for (file in entry.affectedFiles) {
                paths << file.path
            }
        }
    }
    return paths
}

// ---------------------------------------------------------------------------------------------
// Stage: Prepare
// ---------------------------------------------------------------------------------------------

// Safety net for the monorepo, on top of the job's Included Regions: a push that does not touch
// this service (nor the shared CI code) must not rebuild or republish it.
// Manual builds, first builds or builds without changelog always run.
def detectChanges() {
    def paths = []
    try {
        paths = changedPaths()
    } catch (Throwable t) {
        echo "Notice: could not read changelog (${t.message}); building ${env.SERVICE} anyway."
    }
    if (paths.isEmpty()) {
        env.SERVICE_CHANGED = 'true'
        echo ">>> No changelog available (manual/first build): ${env.SERVICE} will be built."
    } else {
        def relevant = paths.findAll { it.startsWith("${env.SERVICE_DIR}/") || it.startsWith('Projeto_2/ci/') }
        env.SERVICE_CHANGED = relevant.isEmpty() ? 'false' : 'true'
        echo ">>> Changed files: ${paths.size()} (relevant to ${env.SERVICE}: ${relevant.size()}) -> SERVICE_CHANGED=${env.SERVICE_CHANGED}"
    }
    env.COMMIT_SHA = env.GIT_COMMIT ?: runOut('git rev-parse HEAD')
    env.COMMIT_SHORT = env.COMMIT_SHA.substring(0, 7)
    echo ">>> ${env.SERVICE} @ commit ${env.COMMIT_SHA} (${env.GIT_BRANCH ?: 'unknown branch'})"
}

def isMainBranch() {
    return env.GIT_BRANCH in ['origin/main', 'main'] || env.BRANCH_NAME == 'main'
}

// ---------------------------------------------------------------------------------------------
// Stage: Build, Test & Analyse
// One Maven invocation: compile, unit tests (+ JaCoCo), PIT on the domain classes, packaging,
// integration tests and SpotBugs. All the configuration lives in the service's pom.xml.
// The pom's ci-git-commit profile (activated by GIT_COMMIT) stamps the commit into build-info.
// ---------------------------------------------------------------------------------------------

def mavenVerify() {
    def extra = extraMavenArgs()
    if (extra) {
        echo ">>> Controlled-failure run, MAVEN_ARGS:${extra} (this build never publishes an image)"
    }
    dir(env.SERVICE_DIR) {
        run("${mvnw()} -B clean verify${extra}")
    }
}

// Optional job parameter MAVEN_ARGS: extra -Dkey=value flags to tighten a gate and show it blocking the pipeline
// (e.g. -Dpit.mutation.threshold=90, -Dspotbugs.threshold=Low). Anything else is refused, so the parameter cannot
// inject commands into sh/bat.
def extraMavenArgs() {
    def raw = (params.MAVEN_ARGS ?: '').trim()
    if (!raw) {
        return ''
    }
    def flags = raw.split(/\s+/) as List
    def refused = flags.findAll { !(it ==~ /-D[A-Za-z0-9_.\-]+=[A-Za-z0-9_.,:\-]*/) }
    if (refused) {
        error("MAVEN_ARGS only accepts -Dkey=value flags; refused: ${refused.join(' ')}")
    }
    return ' ' + flags.join(' ')
}

// A build with MAVEN_ARGS is an experiment: its gates were changed, so its image is never published.
def isExperimentBuild() {
    return ((params.MAVEN_ARGS ?: '').trim()) as boolean
}

def publishReports() {
    dir(env.SERVICE_DIR) {
        junit testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml', allowEmptyResults: true
        archiveArtifacts artifacts: 'target/site/jacoco/**, target/site/jacoco-it/**, target/pit-reports/**, target/spotbugs*.xml, target/spotbugs.html', allowEmptyArchive: true
        recordSafely('unit-coverage', 'Cobertura: testes unitários', 'JACOCO', 'target/site/jacoco/jacoco.xml')
        recordSafely('integration-coverage', 'Cobertura: testes de integração', 'JACOCO', 'target/site/jacoco-it/jacoco.xml')
        recordSafely('mutation', 'Mutação: classes de domínio (PIT)', 'PIT', 'target/pit-reports/mutations.xml')
    }
}

def recordSafely(String id, String name, String parser, String pattern) {
    if (!fileExists(pattern)) {
        echo "Notice: ${pattern} not found, '${name}' not recorded."
        return
    }
    try {
        // Generated MapStruct mappers (*MapperImpl) live under generated-sources, not src/main/java.
        // Paths are relative to the current dir(), which publishReports() already sets to SERVICE_DIR.
        recordCoverage(id: id, name: name, tools: [[parser: parser, pattern: pattern]],
            sourceDirectories: [[path: 'src/main/java'],
                                [path: 'target/generated-sources/annotations']])
    } catch (Throwable t) {
        echo "Notice: '${name}' could not be recorded: ${t.message}"
    }
}

// ---------------------------------------------------------------------------------------------
// Stage: Container Image
// Tag = <pom version>-<short commit>, never :latest. OCI labels link the image to the commit.
// ---------------------------------------------------------------------------------------------

def imageName() {
    def registry = env.REGISTRY ?: 'ghcr.io'
    def namespace = (env.REGISTRY_NAMESPACE ?: 'rafaelbrandao04').toLowerCase()
    return "${registry}/${namespace}/${env.SERVICE}"
}

def projectVersion() {
    def info = "${env.SERVICE_DIR}/target/classes/META-INF/build-info.properties"
    if (!fileExists(info)) {
        error("${info} not found: the Maven build must run before the image build.")
    }
    def line = readFile(file: info, encoding: 'UTF-8').readLines().find { it.startsWith('build.version=') }
    if (!line) {
        error("build.version missing from ${info}")
    }
    return line.substring('build.version='.length()).trim()
}

// Runs the body with an isolated Docker client config inside the workspace, so registry
// credentials never land in the Jenkins service profile and are wiped after every build.
// The "auths" entry matters: with no auth entry the CLI switches to the platform credential
// helper (wincred on Windows), one store shared by every job of the service account, so the
// logout of one build erased the login of another running in parallel.
def withDockerConfig(Closure body) {
    def cfgDir = '.docker-ci'
    def registry = env.REGISTRY ?: 'ghcr.io'
    def pluginsDir = env.DOCKER_CLI_PLUGINS_DIR ?: ''
    def plugins = pluginsDir ? ", \"cliPluginsExtraDirs\": [\"${pluginsDir.replace('\\', '\\\\')}\"]" : ''
    def json = "{ \"auths\": { \"${registry}\": {} }${plugins} }\n"
    writeFile file: "${cfgDir}/config.json", text: json, encoding: 'UTF-8'
    def sep = isUnix() ? '/' : '\\'
    try {
        withEnv(["DOCKER_CONFIG=${env.WORKSPACE}${sep}${cfgDir}"]) {
            body()
        }
    } finally {
        dir(cfgDir) {
            deleteDir()
        }
    }
}

def buildImage() {
    env.IMAGE_VERSION = projectVersion()
    env.IMAGE_NAME = imageName()
    env.IMAGE_TAG = "${env.IMAGE_VERSION}-${env.COMMIT_SHORT}"
    env.IMAGE_REF = "${env.IMAGE_NAME}:${env.IMAGE_TAG}"
    def source = (env.GIT_URL ?: '').replaceAll(/\.git$/, '')

    withDockerConfig {
        run('docker version')
        dir(env.SERVICE_DIR) {
            run("docker build -t ${env.IMAGE_REF} " +
                "--label org.opencontainers.image.revision=${env.COMMIT_SHA} " +
                "--label org.opencontainers.image.version=${env.IMAGE_VERSION} " +
                "--label org.opencontainers.image.title=${env.SERVICE} " +
                (source ? "--label org.opencontainers.image.source=${source} " : '') +
                "--label pt.isep.psoft.ci.build=${env.JOB_NAME}-${env.BUILD_NUMBER} .")
        }
        env.IMAGE_ID = runOut("docker image inspect --format \"{{.Id}}\" ${env.IMAGE_REF}")
        def revision = runOut("docker image inspect --format \"{{index .Config.Labels \\\"org.opencontainers.image.revision\\\"}}\" ${env.IMAGE_REF}")
        if (revision != env.COMMIT_SHA) {
            error("Image label revision (${revision}) does not match the commit (${env.COMMIT_SHA}).")
        }
        // The image must be runnable: JRE present and the application jar in place.
        run("docker run --rm --entrypoint java ${env.IMAGE_REF} -version")
        run("docker run --rm --entrypoint ls ${env.IMAGE_REF} -l /app/app.jar")
    }
    currentBuild.description = env.IMAGE_TAG
    echo ">>> Built ${env.IMAGE_REF} (${env.IMAGE_ID}) from commit ${env.COMMIT_SHA}"
}

// ---------------------------------------------------------------------------------------------
// Stage: Publish Image
// Push, read the registry digest, then remove the local copy and pull it back by digest to prove
// the published image is the one that was built. image.properties is archived for the CD jobs.
// ---------------------------------------------------------------------------------------------

def publishImage() {
    def registry = env.REGISTRY ?: 'ghcr.io'
    def credentialsId = env.REGISTRY_CREDENTIALS_ID ?: 'ghcr-credentials'

    withDockerConfig {
        withCredentials([usernamePassword(credentialsId: credentialsId, usernameVariable: 'REG_USR', passwordVariable: 'REG_PSW')]) {
            if (isUnix()) {
                sh "echo \"\$REG_PSW\" | docker login ${registry} -u \"\$REG_USR\" --password-stdin"
            } else {
                bat "@echo %REG_PSW%| docker login ${registry} -u %REG_USR% --password-stdin"
            }
            try {
                run("docker push ${env.IMAGE_REF}")
                def digests = runOut("docker image inspect --format \"{{join .RepoDigests \\\",\\\"}}\" ${env.IMAGE_REF}")
                def digestRef = null
                for (String candidate : digests.split(',')) {
                    if (candidate.trim().startsWith("${env.IMAGE_NAME}@")) {
                        digestRef = candidate.trim()
                    }
                }
                if (!digestRef) {
                    error("No registry digest found for ${env.IMAGE_NAME} (RepoDigests: ${digests}).")
                }
                env.IMAGE_DIGEST_REF = digestRef
                env.IMAGE_DIGEST = digestRef.substring(digestRef.indexOf('@') + 1)

                // Pull-back check: same content, fetched from the registry by digest.
                run("docker image rm ${env.IMAGE_REF}")
                run("docker pull ${env.IMAGE_DIGEST_REF}")
                def pulledId = runOut("docker image inspect --format \"{{.Id}}\" ${env.IMAGE_DIGEST_REF}")
                if (pulledId != env.IMAGE_ID) {
                    error("Pulled image ${pulledId} differs from the built image ${env.IMAGE_ID}.")
                }
                run("docker tag ${env.IMAGE_DIGEST_REF} ${env.IMAGE_REF}")
                echo ">>> Pull check OK: ${env.IMAGE_DIGEST_REF} has the same image ID as the build (${pulledId})."
            } finally {
                run("docker logout ${registry}")
            }
        }
    }

    def props = [
        "service=${env.SERVICE}",
        "image=${env.IMAGE_NAME}",
        "tag=${env.IMAGE_TAG}",
        "digest=${env.IMAGE_DIGEST}",
        "ref=${env.IMAGE_DIGEST_REF}",
        "version=${env.IMAGE_VERSION}",
        "commit=${env.COMMIT_SHA}",
        "job=${env.JOB_NAME}",
        "build=${env.BUILD_NUMBER}"
    ].join('\n') + '\n'
    writeFile file: 'image/image.properties', text: props, encoding: 'UTF-8'
    archiveArtifacts artifacts: 'image/image.properties', fingerprint: true
    currentBuild.description = "${env.IMAGE_TAG} (${env.IMAGE_DIGEST.substring(0, 19)})"
    echo ">>> Published ${env.IMAGE_REF}\n${props}"
}

def summary() {
    if (env.SERVICE_CHANGED == 'false') {
        echo ">>> No changes under ${env.SERVICE_DIR}/ or Projeto_2/ci/: build and publication skipped."
    } else if (env.IMAGE_DIGEST_REF) {
        echo ">>> ${env.SERVICE}: ${env.IMAGE_DIGEST_REF} (tag ${env.IMAGE_TAG}, commit ${env.COMMIT_SHA})"
    }
}

return this
