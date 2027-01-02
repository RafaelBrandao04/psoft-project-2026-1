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
//   PACT_BROKER_URL             Pact Broker as seen from the Jenkins host  (default: http://localhost:9292)
//   PACT_BROKER_CREDENTIALS_ID  Username/password credential ID            (default: pact-broker-credentials)
//   PACT_CAN_I_DEPLOY_IGNORE    providers can-i-deploy skips while they are deployed nowhere (comma list)
//
// Optional in the Jenkinsfile: PACTICIPANTS, the broker names built by this service (default: SERVICE).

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
// Always built: manual builds, builds without changelog, and the build after one that did not succeed (the
// changelog only covers the commits since that build, so what it left unpublished would be lost).
// Skipped builds end as NOT_BUILT (see summary) and are ignored here.
def reasonToBuildAnyway() {
    if (currentBuild.getBuildCauses('hudson.model.Cause$UserIdCause').size() > 0) {
        return 'started by hand'
    }
    def previous = currentBuild.previousBuild
    while (previous != null && previous.result == 'NOT_BUILT') {
        previous = previous.previousBuild
    }
    if (previous != null && previous.result != 'SUCCESS') {
        return "build #${previous.number} ended as ${previous.result}"
    }
    return ''
}

def detectChanges() {
    def paths = []
    try {
        paths = changedPaths()
    } catch (Throwable t) {
        echo "Notice: could not read changelog (${t.message}); building ${env.SERVICE} anyway."
    }
    def anyway = reasonToBuildAnyway()
    if (anyway) {
        env.SERVICE_CHANGED = 'true'
        echo ">>> ${env.SERVICE} will be built whatever changed: ${anyway}."
    } else if (paths.isEmpty()) {
        env.SERVICE_CHANGED = 'true'
        echo ">>> No changelog available (first build): ${env.SERVICE} will be built."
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
// Stage: Contracts (consumer-driven contracts in the Pact Broker)
// 1. Publishes the pacts this service wrote as a consumer (target/pacts), versioned by commit and branch.
// 2. Verifies this service as a provider against the pacts its consumers published (main branch and
//    every version deployed or released) and records the result in the broker. A broken contract fails
//    here, before an image exists. Pending pacts (a consumer expectation never verified yet) are
//    reported but do not fail the provider: can-i-deploy blocks that consumer instead.
// can-i-deploy and record-deployment (below) are for the deployment pipelines.
// ---------------------------------------------------------------------------------------------

def pactCliImage() {
    return 'pactfoundation/pact-cli:1.5.0.5'
}

def pactBrokerUrl() {
    return env.PACT_BROKER_URL ?: 'http://localhost:9292'
}

// The CLI runs in a container, where localhost is the container itself: a broker on the Jenkins host
// is reached through host.docker.internal, mapped to the host gateway on Docker Desktop and on Linux.
def pactBrokerUrlForContainer() {
    return pactBrokerUrl().replaceFirst(/:\/\/(localhost|127\.0\.0\.1)(?=[:\/]|$)/, '://host.docker.internal')
}

def branchName() {
    return (env.BRANCH_NAME ?: env.GIT_BRANCH ?: 'main').replaceFirst(/^origin\//, '')
}

// The broker names of this service's deployable parts, all built from the same commit
// (lms-books: the command side and the query side). Defaults to the service name.
def pacticipants() {
    return (env.PACTICIPANTS ?: env.SERVICE).split(',').collect { it.trim() }.findAll { it }
}

// PACT_BROKER_USERNAME / PACT_BROKER_PASSWORD exist only inside the body; the CLI container and
// the Pact JUnit verifier read them from the environment, never from a command line.
def withPactBroker(Closure body) {
    def credentialsId = env.PACT_BROKER_CREDENTIALS_ID ?: 'pact-broker-credentials'
    withCredentials([usernamePassword(credentialsId: credentialsId,
            usernameVariable: 'PACT_BROKER_USERNAME', passwordVariable: 'PACT_BROKER_PASSWORD')]) {
        withEnv(["PACT_BROKER_URL=${pactBrokerUrl()}"]) {
            body()
        }
    }
}

def pactCli(String args, String pactDir = null) {
    def volume = pactDir ? "-v \"${pactDir}:/pacts\" " : ''
    withDockerConfig {
        run("docker run --rm --add-host=host.docker.internal:host-gateway " +
            "-e PACT_BROKER_BASE_URL=${pactBrokerUrlForContainer()} -e PACT_BROKER_USERNAME -e PACT_BROKER_PASSWORD " +
            "${volume}${pactCliImage()} pact-broker ${args}")
    }
}

// Names of the files under <folder> (recursively) that end with <suffix>; no plugin needed.
def listFiles(String folder, String suffix) {
    if (!fileExists(folder)) {
        return []
    }
    def out = isUnix() ? sh(returnStdout: true, script: "find \"${folder}\" -name '*${suffix}' 2>/dev/null || true")
                       : bat(returnStdout: true, script: "@dir /s /b \"${folder.replace('/', '\\')}\\*${suffix}\" 2>nul & exit /b 0")
    return out.readLines().collect { it.trim() }.findAll { it.endsWith(suffix) }
              .collect { it.replaceAll(/^.*[\\\/]/, '') }
}

def contracts() {
    def pactDir = "${env.SERVICE_DIR}/target/pacts"
    def pacts = listFiles(pactDir, '.json')
    // Provider verification against the broker: the *FromPactBrokerCDCIT classes of the service,
    // left out of `verify` (which has no broker) and run here with the version to record.
    def tests = listFiles("${env.SERVICE_DIR}/src/test/java", 'FromPactBrokerCDCIT.java')
            .collect { it.replace('.java', '') }
    if (pacts.isEmpty() && tests.isEmpty()) {
        echo ">>> ${env.SERVICE} has no consumer pacts and no provider verification yet: nothing to do with the broker."
        return
    }
    withPactBroker {
        if (pacts) {
            publishPacts(pactDir, pacts.size())
        } else {
            echo ">>> ${env.SERVICE} wrote no consumer pacts: nothing to publish."
        }
        if (tests) {
            verifyContractsWithBroker(tests)
        } else {
            echo ">>> ${env.SERVICE} has no provider verification against the broker (*FromPactBrokerCDCIT)."
        }
    }
}

def publishPacts(String pactDir, int count) {
    def absolute = "${env.WORKSPACE}/${pactDir}"
    if (!isUnix()) {
        absolute = absolute.replace('/', '\\')
    }
    echo ">>> Publishing ${count} pact(s) of ${env.SERVICE} as version ${env.COMMIT_SHA} (branch ${branchName()})"
    pactCli("publish /pacts --consumer-app-version ${env.COMMIT_SHA} --branch ${branchName()}" +
            (env.BUILD_URL ? " --build-url ${env.BUILD_URL}" : ''), absolute)
}

def verifyContractsWithBroker(List tests) {
    echo ">>> Verifying ${env.SERVICE} as provider against the broker: ${tests.join(', ')}"
    dir(env.SERVICE_DIR) {
        run("${mvnw()} -B failsafe:integration-test failsafe:verify -Dit.test=${tests.join(',')} " +
            "-Dpact.verifier.publishResults=true -Dpact.provider.version=${env.COMMIT_SHA} " +
            "-Dpact.provider.branch=${branchName()}")
    }
}

// For the deployment pipelines: is this commit of every pacticipant of the service compatible
// with what is deployed in <environment>? Waits up to 1 min for verification results still running.
// PACT_CAN_I_DEPLOY_IGNORE (comma list) skips providers that are not deployed anywhere yet.
def canIDeploy(String environment) {
    def version = env.DEPLOY_COMMIT ?: env.COMMIT_SHA
    def args = pacticipants().collect { "--pacticipant ${it} --version ${version}" }.join(' ')
    def ignored = (env.PACT_CAN_I_DEPLOY_IGNORE ?: '').split(',').collect { it.trim() }.findAll { it }
    args += ignored.collect { " --ignore ${it}" }.join('')
    withPactBroker {
        pactCli("can-i-deploy ${args} --to-environment ${environment} --retry-while-unknown 6 --retry-interval 10")
    }
}

// After a successful deployment: tells the broker which version runs in <environment>, so the
// providers keep verifying it (deployedOrReleased) and can-i-deploy checks against it.
def recordDeployment(String environment) {
    def version = env.DEPLOY_COMMIT ?: env.COMMIT_SHA
    withPactBroker {
        pacticipants().each { pacticipant ->
            pactCli("record-deployment --pacticipant ${pacticipant} --version ${version} --environment ${environment}")
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Stage: Smoke Tests & Post-Deploy Validation (ODSOFT 3.6, base for 3.1 / 3.2)
// Used by the promotion pipelines (promotion.groovy); Blue/Green and Canary call the same
// Python suite through their bash adapters (blue-green-validation.sh, canary-validation.sh).
// Runs stdlib-only Python 3 scripts on both Windows (bat) and Linux (sh) agents and always
// publishes JUnit XML + JSON reports (even when a check fails and blocks progression).
//
// Optional Jenkins global properties:
//   PYTHON_CMD                  Python 3 executable            (default: python3 on Unix, python on Windows)
//   GATEWAY_URL                 Traefik gateway base URL       (default: http://localhost:8000)
//   LMS_LIBRARIAN_CRED_ID       Username/password credential ID for LIBRARIAN test account (optional)
//   LMS_READER_CRED_ID          Username/password credential ID for READER test account (optional)
// ---------------------------------------------------------------------------------------------

def pythonCmd() {
    if (env.PYTHON_CMD) {
        return env.PYTHON_CMD
    }
    return isUnix() ? 'python3' : 'python'
}

// Binds optional Jenkins credentials into LMS_* env vars so passwords never appear on CLI args.
def withValidationCredentials(Closure body) {
    def creds = []
    if (env.LMS_LIBRARIAN_CRED_ID) {
        creds << usernamePassword(credentialsId: env.LMS_LIBRARIAN_CRED_ID,
            usernameVariable: 'LMS_LIBRARIAN_USER', passwordVariable: 'LMS_LIBRARIAN_PASS')
    }
    if (env.LMS_READER_CRED_ID) {
        creds << usernamePassword(credentialsId: env.LMS_READER_CRED_ID,
            usernameVariable: 'LMS_READER_USER', passwordVariable: 'LMS_READER_PASS')
    }
    if (creds) {
        withCredentials(creds) {
            body()
        }
    } else {
        body()
    }
}

def _sanitizeReportName(String raw) {
    return raw.replaceAll(/[^A-Za-z0-9._-]/, '_')
}

def _validateInjectFailure(String value, List allowed) {
    if (!(value in allowed)) {
        error("Invalid injectFailure '${value}'. Allowed values: ${allowed.join(', ')}")
    }
    return value
}

def _runValidationScript(String scriptPath, String reportPrefix, List args) {
    def safePrefix = _sanitizeReportName(reportPrefix)
    def junitPath = "validation-reports/${safePrefix}.xml"
    def jsonPath = "validation-reports/${safePrefix}.json"
    // Clear stale reports from earlier builds so `finally` never publishes outdated XML/JSON.
    run(isUnix() ? "rm -f \"${junitPath}\" \"${jsonPath}\""
                 : "del /q \"${junitPath.replace('/', '\\')}\" \"${jsonPath.replace('/', '\\')}\" 2>nul || exit /b 0")
    def fullArgs = args + ['--junit-xml', junitPath, '--json-report', jsonPath]
    def cmd = ([pythonCmd(), scriptPath] + fullArgs).collect { String a ->
        a.contains(' ') ? "\"${a}\"" : a
    }.join(' ')
    try {
        withValidationCredentials {
            run(cmd)
        }
    } finally {
        junit testResults: junitPath, allowEmptyResults: true
        archiveArtifacts artifacts: "${junitPath}, ${jsonPath}", allowEmptyArchive: true
    }
}

def smokeTest(Map cfg = [:]) {
    def environment = (cfg.environment ?: 'dev').toString()
    def service = (cfg.service ?: env.SERVICE ?: 'all').toString()
    def gatewayUrl = (cfg.gatewayUrl ?: env.GATEWAY_URL ?: 'http://localhost:8000').toString()
    def expectedCommit = cfg.containsKey('expectedCommit') ? cfg.expectedCommit : (env.DEPLOY_COMMIT ?: env.COMMIT_SHA)
    def retries = (cfg.retries ?: 15).toString()
    def retryInterval = (cfg.retryInterval ?: 2).toString()
    def injectFailure = _validateInjectFailure(
        (cfg.injectFailure ?: 'none').toString(),
        ['none', 'commit-mismatch', 'health-down', 'functional-404']
    )

    def args = [
        '--env', environment,
        '--service', service,
        '--gateway-url', gatewayUrl,
        '--retries', retries,
        '--retry-interval', retryInterval,
        '--inject-failure', injectFailure,
    ]
    if (cfg.serviceUrl) {
        def urls = (cfg.serviceUrl instanceof List) ? cfg.serviceUrl : [cfg.serviceUrl]
        urls.each { u -> args.addAll(['--service-url', u.toString()]) }
    }
    if (cfg.noDefaultServiceUrls) {
        args << '--no-default-service-urls'
    }
    if (expectedCommit) {
        args.addAll(['--expected-commit', expectedCommit.toString()])
    }
    if (cfg.hostHeader) {
        args.addAll(['--host-header', cfg.hostHeader.toString()])
    }
    if (cfg.bootstrapIsbn) {
        args.addAll(['--bootstrap-isbn', cfg.bootstrapIsbn.toString()])
    }

    echo ">>> Running smoke tests: env=${environment}, service=${service}, gateway=${gatewayUrl}"
    _runValidationScript('Projeto_2/ci/validation/smoke_test.py', "smoke-${environment}-${service}", args)
}

def postDeployValidation(Map cfg = [:]) {
    def environment = (cfg.environment ?: 'staging').toString()
    def service = (cfg.service ?: env.SERVICE ?: 'all').toString()
    def gatewayUrl = (cfg.gatewayUrl ?: env.GATEWAY_URL ?: 'http://localhost:8000').toString()
    def expectedCommit = cfg.containsKey('expectedCommit') ? cfg.expectedCommit : (env.DEPLOY_COMMIT ?: env.COMMIT_SHA)
    def probeCount = (cfg.probeCount ?: 1).toString()
    def retries = (cfg.retries ?: 15).toString()
    def retryInterval = (cfg.retryInterval ?: 2).toString()
    def injectFailure = _validateInjectFailure(
        (cfg.injectFailure ?: 'none').toString(),
        ['none', 'commit-mismatch', 'latency-breach', 'functional-mismatch']
    )

    def args = [
        '--env', environment,
        '--service', service,
        '--gateway-url', gatewayUrl,
        '--probe-count', probeCount,
        '--retries', retries,
        '--retry-interval', retryInterval,
        '--inject-failure', injectFailure,
    ]
    if (cfg.serviceUrl) {
        def urls = (cfg.serviceUrl instanceof List) ? cfg.serviceUrl : [cfg.serviceUrl]
        urls.each { u -> args.addAll(['--service-url', u.toString()]) }
    }
    if (cfg.noDefaultServiceUrls) {
        args << '--no-default-service-urls'
    }
    if (expectedCommit) {
        args.addAll(['--expected-commit', expectedCommit.toString()])
    }
    if (cfg.hostHeader) {
        args.addAll(['--host-header', cfg.hostHeader.toString()])
    }
    if (cfg.maxLatencyMs) {
        args.addAll(['--max-latency-ms', cfg.maxLatencyMs.toString()])
    }
    if (cfg.bootstrapIsbn) {
        args.addAll(['--bootstrap-isbn', cfg.bootstrapIsbn.toString()])
    }

    echo ">>> Running post-deploy validation: env=${environment}, service=${service}, gateway=${gatewayUrl}"
    _runValidationScript('Projeto_2/ci/validation/post_deploy_validation.py', "post-deploy-${environment}-${service}", args)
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
        // The image must be runnable: JRE present and the application (jar extracted in layers) in place.
        run("docker run --rm --entrypoint java ${env.IMAGE_REF} -version")
        run("docker run --rm --entrypoint ls ${env.IMAGE_REF} -l /app/META-INF/build-info.properties")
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
        // Not SUCCESS: jobs that copy the image of the last successful build would find none here
        currentBuild.result = 'NOT_BUILT'
    } else if (env.IMAGE_DIGEST_REF) {
        echo ">>> ${env.SERVICE}: ${env.IMAGE_DIGEST_REF} (tag ${env.IMAGE_TAG}, commit ${env.COMMIT_SHA})"
    }
}

return this
