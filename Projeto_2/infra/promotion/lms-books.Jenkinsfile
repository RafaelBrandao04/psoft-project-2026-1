// Projeto_2/infra/promotion/lms-books.Jenkinsfile
// Service A: every image that lms-books-ci publishes goes to production with no manual step, if Development and Staging
// accept it (ISSUE-15 / #44, ODSOFT 3.1). The steps are in promotion.groovy.
//
// Jenkins job lms-books-cd (Pipeline script from SCM, no SCM trigger: the CI starts it):
//   Script Path      Projeto_2/infra/promotion/lms-books.Jenkinsfile
// The first build is by hand: only then does Jenkins know the parameters and the trigger.

def promotion

pipeline {
    agent any

    triggers { upstream(upstreamProjects: 'lms-books-ci', threshold: hudson.model.Result.SUCCESS) }

    options {
        disableConcurrentBuilds()
        disableRestartFromStage()            // a restart in the middle would skip the stages before
        buildDiscarder(logRotator(numToKeepStr: '30'))
        timeout(time: 2, unit: 'HOURS')
    }

    parameters {
        string(name: 'CI_BUILD', defaultValue: '', trim: true,
               description: 'Build of lms-books-ci to promote. Empty: the one that started this job, or the last successful one.')
        choice(name: 'SCENARIO', choices: ['normal', 'staging-failure', 'production-failure'],
               description: 'The failures are induced in the tests: Staging blocks the promotion; production goes back to the previous version.')
    }

    environment {
        SERVICE = 'lms-books'
        SERVICE_DIR = 'Projeto_2/services/lms-books'
        CI_JOB = 'lms-books-ci'
        PACTICIPANTS = 'lms-books,lms-books-query'
    }

    stages {
        stage('Candidate') {
            steps {
                script {
                    promotion = load('Projeto_2/infra/promotion/promotion.groovy').setup()
                    env.HAS_CANDIDATE = promotion.readCandidate() ? 'yes' : 'no'
                }
            }
        }
        stage('Development') {
            when { environment name: 'HAS_CANDIDATE', value: 'yes' }
            steps { script { promotion.promote('development') } }
        }
        stage('Staging') {
            when { environment name: 'HAS_CANDIDATE', value: 'yes' }
            steps { script { promotion.promote('staging', params.SCENARIO == 'staging-failure' ? 'functional-404' : '') } }
        }
        stage('Production') {
            when { environment name: 'HAS_CANDIDATE', value: 'yes' }
            steps {
                script {
                    promotion.promote('production', params.SCENARIO == 'production-failure' ? 'functional-mismatch' : '')
                    currentBuild.description = "${env.CANDIDATE_TAG}: in production"
                }
            }
        }
    }

    post { always { script { promotion.archiveRecord() } } }
}
