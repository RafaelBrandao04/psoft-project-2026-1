// Projeto_2/infra/promotion/lms-authnusers.Jenkinsfile
// Service B: every image that lms-authnusers-ci publishes goes to Development and Staging; production waits for a
// person, who is notified by e-mail with the link to Staging (ISSUE-15 / #44, ODSOFT 3.2). The steps are in
// promotion.groovy.
//
// Jenkins job lms-authnusers-cd (Pipeline script from SCM, no SCM trigger: the CI starts it):
//   Script Path      Projeto_2/infra/promotion/lms-authnusers.Jenkinsfile
// The first build is by hand: only then does Jenkins know the parameters and the trigger.
// Needs the SMTP server of "E-mail Notification" (Manage Jenkins -> System; infra/MailpitDockerCompose.yml, port 1025)
// and the e-mail of the Jenkins user.
// Global properties, optional: LMS_NOTIFY_EMAIL (when who started it has no e-mail), LMS_APPROVERS (Jenkins users that
// can decide, comma list; administrators always can), LMS_STAGING_URL.

def promotion

pipeline {
    agent none                               // the wait for the decision must not hold an executor

    triggers { upstream(upstreamProjects: 'lms-authnusers-ci', threshold: hudson.model.Result.SUCCESS) }

    options {
        disableConcurrentBuilds()
        disableRestartFromStage()            // a restart in "Production" would skip the approval
        skipDefaultCheckout()
        buildDiscarder(logRotator(numToKeepStr: '30'))
    }

    parameters {
        string(name: 'CI_BUILD', defaultValue: '', trim: true,
               description: 'Build of lms-authnusers-ci to promote. Empty: the one that started this job, or the last successful one.')
        string(name: 'APPROVAL_MINUTES', defaultValue: '1440', trim: true,
               description: 'Time to decide. After it the promotion expires.')
        choice(name: 'SCENARIO', choices: ['normal', 'staging-failure', 'skip-approval', 'production-failure'],
               description: 'skip-approval: tries to reach production without a decision and must be refused. '
                          + 'The failures are induced in the tests.')
    }

    environment {
        SERVICE = 'lms-authnusers'
        SERVICE_DIR = 'Projeto_2/services/lms-authnusers'
        CI_JOB = 'lms-authnusers-ci'
    }

    stages {
        stage('Candidate') {
            agent any
            steps {
                script {
                    if (!(params.APPROVAL_MINUTES ==~ /[1-9]\d{0,4}/)) { error 'APPROVAL_MINUTES must be a number of minutes' }
                    checkoutSame()
                    promotion = load('Projeto_2/infra/promotion/promotion.groovy').setup()
                    env.HAS_CANDIDATE = promotion.readCandidate() ? 'yes' : 'no'
                }
            }
        }
        stage('Development') {
            when { beforeAgent true; environment name: 'HAS_CANDIDATE', value: 'yes' }
            agent any
            options { timeout(time: 1, unit: 'HOURS') }
            steps { script { checkoutSame(); promotion.promote('development') } }
        }
        stage('Staging') {
            when { beforeAgent true; environment name: 'HAS_CANDIDATE', value: 'yes' }
            agent any
            options { timeout(time: 1, unit: 'HOURS') }
            steps {
                script {
                    checkoutSame()
                    promotion.promote('staging', params.SCENARIO == 'staging-failure' ? 'functional-404' : '', true)
                    if (params.SCENARIO != 'skip-approval') { promotion.notifyApprover(params.APPROVAL_MINUTES) }
                }
            }
        }
        stage('Approval') {
            when { expression { env.HAS_CANDIDATE == 'yes' && params.SCENARIO != 'skip-approval' } }
            steps { script { promotion.waitForDecision(params.APPROVAL_MINUTES) } }
        }
        stage('Production') {
            when {
                beforeAgent true
                expression { env.HAS_CANDIDATE == 'yes' && (env.DECISION == 'approved' || params.SCENARIO == 'skip-approval') }
            }
            agent any
            options { timeout(time: 1, unit: 'HOURS') }
            steps {
                script {
                    promotion.requireApproval()
                    checkoutSame()
                    promotion.promote('production', params.SCENARIO == 'production-failure' ? 'functional-mismatch' : '')
                    currentBuild.description = "${env.CANDIDATE_TAG}: ${env.DECISION}, in production"
                }
            }
        }
    }

    post {
        always {
            node('') {
                script {
                    checkoutSame()
                    if (promotion) {
                        promotion.removeStaging()
                        promotion.archiveRecord()
                    }
                }
            }
        }
    }
}

// The branch may move while the build waits for the decision: every stage uses the scripts of the first one
def checkoutSame() {
    def commit = checkout(scm).GIT_COMMIT
    if (!env.PIPELINE_COMMIT) {
        env.PIPELINE_COMMIT = commit
    } else if (commit != env.PIPELINE_COMMIT) {
        def git = "git checkout --quiet --force ${env.PIPELINE_COMMIT}"
        if (isUnix()) { sh git } else { bat git }
    }
}
