// Projeto_1/.Jenkinsfile
// Pipeline for DEV Job (Continuous Integration + Deploy to DEV)
// Triggered on push via Webhook Relay (or GitHub / Bitbucket Webhook)
//
// Monorepo layout: Project 1 (monolith) lives in the 'Projeto_1/' subfolder.
// Jenkins job "Script Path" must be 'Projeto_1/.Jenkinsfile'. Every step that touches
// Maven, target/, deploy/ or the artifact folders runs inside dir(P1_DIR), so all the
// relative paths used by this pipeline and by deploy/jenkins-deploy.groovy keep working.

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

pipeline {
    agent any

    options {
        // Grant permission to downstream UAT jobs to copy archived artifacts
        copyArtifactPermission('lms-uat,lms-private-uat,LMS-private-uat,LMS-uat,*')
        disableConcurrentBuilds()
    }

    environment {
        JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8 -Djava.awt.headless=true'
        UAT_JOB_NAME = 'lms-uat'
        // Subfolder of the monorepo that contains Project 1
        P1_DIR = 'Projeto_1'
    }

    stages {
        stage('Detect P1 Changes') {
            steps {
                script {
                    // Safety net for the monorepo: a push that only touches Project 2 (or other
                    // folders) must not rebuild/redeploy Project 1. Manual builds, first builds or
                    // builds without changelog always run (empty change list => build).
                    def paths = []
                    try {
                        paths = changedPaths()
                    } catch (Throwable t) {
                        echo "Notice: could not read changelog (${t.message}); building Project 1 anyway."
                    }
                    if (paths.isEmpty()) {
                        env.P1_CHANGED = 'true'
                        echo '>>> No changelog available (manual/first build): Project 1 will be built.'
                    } else {
                        def p1Paths = paths.findAll { it.startsWith("${env.P1_DIR}/") }
                        env.P1_CHANGED = p1Paths.isEmpty() ? 'false' : 'true'
                        echo ">>> Changed files: ${paths.size()} (in ${env.P1_DIR}/: ${p1Paths.size()}) -> P1_CHANGED=${env.P1_CHANGED}"
                    }
                }
            }
        }

        stage('Build') {
            when {
                expression { env.P1_CHANGED == 'true' }
            }
            steps {
                echo '>>> Stage 1: Build, Unit Tests, PIT Mutation Testing, Package & Integration Tests'
                timeout(time: 15, unit: 'MINUTES') {
                    dir("${env.P1_DIR}") {
                        script {
                            if (isUnix()) {
                                sh "./mvnw -B clean verify"
                            } else {
                                bat "mvnw.cmd -B clean verify"
                            }
                        }
                    }
                }
            }
            post {
                always {
                    echo '>>> Archiving Test, Mutation, Coverage & Quality Reports as Evidence...'
                    dir("${env.P1_DIR}") {
                        archiveArtifacts artifacts: 'target/pit-reports/**, target/site/jacoco/**, target/site/jacoco-it/**', allowEmptyArchive: true
                        junit testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml', allowEmptyResults: true
                        script {
                            boolean recorded = false
                            try {
                                recordCoverage(id: 'unit-coverage', name: 'Cobertura: testes unitários', tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']])
                                recorded = true
                            } catch (Throwable t) {
                                echo "Notice: Unit coverage could not be recorded: ${t.message}"
                            }
                            try {
                                recordCoverage(id: 'integration-coverage', name: 'Cobertura: testes de integração', tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco-it/jacoco.xml']])
                                recorded = true
                            } catch (Throwable t) {
                                echo "Notice: Integration coverage could not be recorded: ${t.message}"
                            }
                            if (!recorded) {
                                try {
                                    recordCoverage(tools: [[parser: 'JACOCO', pattern: '**/jacoco.xml']])
                                } catch (Throwable t) {
                                    try { jacoco() } catch (Throwable t2) {}
                                }
                            }
                        }
                    }
                }
            }
        }

        stage('Deploy DEV') {
            when {
                allOf {
                    expression { env.P1_CHANGED == 'true' }
                    expression { env.GIT_BRANCH in ['origin/main', 'main'] || env.BRANCH_NAME == 'main' }
                }
            }
            steps {
                echo '>>> Stage 2: Packaging and Deploying to DEV Environment'
                dir("${env.P1_DIR}") {
                    script {
                        // 1. Clean and prepare local artifact directory
                        dir('artifact') {
                            deleteDir()
                        }

                        // 2. Locate built JAR and copy/standardize as artifact/app.jar (binary mode /B to prevent EOF truncation on Windows)
                        if (isUnix()) {
                            sh '''
                                mkdir -p artifact
                                cp target/psoft-g1-*.jar artifact/app.jar
                            '''
                        } else {
                            bat '''
                                if not exist artifact mkdir artifact
                                copy /B /Y target\\psoft-g1-*.jar artifact\\app.jar
                            '''
                        }

                        // 3. Generate release.properties metadata file for traceability
                        def commitSha = env.GIT_COMMIT ?: 'UNKNOWN_COMMIT'
                        def propertiesContent = "job=${env.JOB_NAME}\nCI_JOB=${env.JOB_NAME}\nbuild=${env.BUILD_NUMBER}\nCI_BUILD=${env.BUILD_NUMBER}\ncommit=${commitSha}\nGIT_COMMIT=${commitSha}\n"
                        writeFile file: 'artifact/release.properties', text: propertiesContent, encoding: 'UTF-8'
                        echo "Created artifact/release.properties:\n${propertiesContent}"

                        // 4. Load deploy script and deploy to DEV on DEI VM vs806
                        def deploy = load 'deploy/jenkins-deploy.groovy'
                        deploy.call('dev')

                        // 5. Prepare validated shared folder for downstream UAT job
                        dir('validated') {
                            deleteDir()
                        }
                        if (isUnix()) {
                            sh '''
                                mkdir -p validated
                                cp artifact/app.jar validated/app.jar
                                cp artifact/release.properties validated/release.properties
                            '''
                        } else {
                            bat '''
                                if not exist validated mkdir validated
                                copy /B /Y artifact\\app.jar validated\\app.jar
                                copy /Y artifact\\release.properties validated\\release.properties
                            '''
                        }

                        // 6. Archive validated artifacts with fingerprinting
                        //    (archived relative to Projeto_1/, so downstream jobs still see 'validated/**')
                        archiveArtifacts artifacts: 'validated/**', fingerprint: true, allowEmptyArchive: false

                        // 7. Trigger the downstream UAT Job asynchronously
                        echo ">>> Triggering UAT Job [${UAT_JOB_NAME}] with CI_BUILD=${env.BUILD_NUMBER} and CI_JOB=${env.JOB_NAME}..."
                        try {
                            build job: "${UAT_JOB_NAME}",
                                  parameters: [
                                      string(name: 'CI_BUILD', value: "${env.BUILD_NUMBER}"),
                                      string(name: 'CI_JOB', value: "${env.JOB_NAME}")
                                  ],
                                  wait: false
                        } catch (Exception e) {
                            echo "WARNING: Could not trigger downstream job '${UAT_JOB_NAME}': ${e.message}."
                            echo "Ensure a Pipeline job named '${UAT_JOB_NAME}' exists and is parameterized with CI_BUILD and CI_JOB."
                        }
                    }
                }
            }
        }
    }

    post {
        always {
            echo "CI Pipeline finished with status: ${currentBuild.currentResult}"
        }
        success {
            script {
                if (env.P1_CHANGED == 'false') {
                    echo "Pipeline SUCCESS: no changes under ${env.P1_DIR}/, Project 1 build and DEV deploy were skipped."
                } else {
                    echo "Pipeline SUCCESS: Build passed quality gates and deployed to DEV."
                }
            }
        }
        failure {
            echo "Pipeline FAILURE: Build or deployment failed."
        }
    }
}
