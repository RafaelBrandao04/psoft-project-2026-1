// Projeto_2/infra/promotion/promotion.groovy
// Promotion of one service through Development, Staging and Production (ISSUE-15 / #44, ODSOFT 3.1 and 3.2).
// Loaded by lms-books.Jenkinsfile (automatic) and lms-authnusers.Jenkinsfile (manual approval).
//
// The image is the one that the CI published, always by digest: nothing is built here. In each environment:
//   contracts (can-i-deploy) -> update (environment.sh deploy) -> tests on every replica -> record in the Broker
// An update that does not get healthy is rolled back by Swarm; tests that fail bring the previous image back.
//
// Production must exist (job lms-environments). Development and Staging are created when they are needed, with the
// images of production, so that Staging rehearses the update that production will get. A run removes the
// environments that it created; the data stays.
//
// The Jenkinsfile sets SERVICE, SERVICE_DIR, CI_JOB and, if they are not the service, PACTICIPANTS.
// Needs the plugin Lockable Resources: both pipelines and all their stages share the same environments.

import groovy.transform.Field

@Field def ci = null
@Field String notes = ''
@Field final List SERVICES = ['lms-books', 'lms-authnusers', 'lms-readers', 'lms-lendings']
@Field final Map IMAGE_VARIABLES = ['lms-books': 'BOOKS_IMAGE', 'lms-authnusers': 'AUTHNUSERS_IMAGE',
                                    'lms-readers': 'READERS_IMAGE', 'lms-lendings': 'LENDINGS_IMAGE']
@Field final Map GATEWAY_PORTS = [development: 8200, staging: 8300, production: 8400]

def setup() {
    ci = load 'Projeto_2/ci/service-pipeline.groovy'
    return this
}

// ------------------------------------------------------------------------------------------- candidate

// The image of the CI build that started this one, of the build in CI_BUILD, or of the last successful build.
// Returns false when that build published no image (for example, a build with MAVEN_ARGS).
def readCandidate() {
    def number = (params.CI_BUILD ?: '').trim()
    if (number && !(number ==~ /\d+/)) { error "CI_BUILD must be a build number: ${number}" }
    if (!number) {
        def upstream = currentBuild.upstreamBuilds.find { it.projectName == env.CI_JOB }
        if (upstream) { number = "${upstream.number}" }
    }
    dir('.candidate') { deleteDir() }
    copyArtifacts projectName: env.CI_JOB, selector: number ? specific(number) : lastSuccessful(), optional: true,
                  filter: 'image/image.properties', target: '.candidate', flatten: true
    if (!fileExists('.candidate/image.properties')) {
        currentBuild.result = 'NOT_BUILT'
        currentBuild.description = "${env.CI_JOB} #${number ?: 'last'} published no image"
        echo ">>> ${currentBuild.description}: nothing to promote"
        return false
    }
    def image = parse(readFile('.candidate/image.properties'))
    if (!(image.ref ==~ /[a-z0-9.\-]+(:\d+)?\/[a-z0-9._\/\-]+@sha256:[0-9a-f]{64}/) || !(image.commit ==~ /[0-9a-f]{40}/)) {
        error "Unexpected image.properties in ${env.CI_JOB} #${number}: ref=${image.ref} commit=${image.commit}"
    }
    if (image.service != env.SERVICE) { error "${env.CI_JOB} published ${image.service} and not ${env.SERVICE}" }
    env.CANDIDATE_REF = image.ref
    env.DEPLOY_COMMIT = image.commit
    env.CANDIDATE_TAG = image.tag
    env.CANDIDATE_BUILD = "${image.job} #${image.build}"
    currentBuild.description = image.tag
    note "Candidate: `${image.tag}` (`${image.ref}`), commit `${image.commit}`, from ${env.CANDIDATE_BUILD}"
    return true
}

// ------------------------------------------------------------------------------------------- one environment

// failure: '' or the failure to induce in the tests, to show what a bad version causes
// keep: leave the environment up at the end, even if this call created it (the approver has to open it)
def promote(String environment, String failure = '', boolean keep = false) {
    lock(resource: 'lms-environments') {
        def before = state(environment)
        boolean created = false
        try {
            if (before.up != 'yes') {
                if (environment == 'production') {
                    error 'Production is not up. Create it with the job lms-environments (TARGET=production, ACTION=up)'
                }
                created = true
                before = create(environment)
            }
            def previous = [image: before["${env.SERVICE}.image"], commit: before["${env.SERVICE}.commit"]]
            syncBroker(environment, before)
            checkContracts(environment)

            withRegistry { bash("./environment.sh deploy ${environment} ${env.SERVICE} ${env.CANDIDATE_REF}") }
            try {
                test(environment, environment, env.DEPLOY_COMMIT, failure)
                ci.recordDeployment(environment)
                note "${environment}: `${env.CANDIDATE_TAG}` deployed and tested (before: `${shortCommit(previous.commit)}`)"
            } catch (e) {
                note "${environment}: `${env.CANDIDATE_TAG}` deployed, but the tests failed"
                restore(environment, previous)
                throw e
            }
        } catch (e) {
            currentBuild.description = "${env.CANDIDATE_TAG}: stopped in ${environment}"
            throw e
        } finally {
            if (created && keep && currentBuild.currentResult == 'SUCCESS') {
                env.CREATED_STAGING = 'yes'
            } else if (created) {
                bash("./environment.sh down ${environment}")
            }
        }
    }
}

def create(String environment) {
    def production = state('production')
    if (production.up != 'yes') {
        error "Production is not up, so there are no versions to create ${environment} with. Run the job lms-environments"
    }
    def replicas = environment == 'development' ? 1 : 2
    def off = ['lms-readers', 'lms-lendings'].findAll { production["${it}.replicas"] == '0' }
    // Measured: up to 320 MB for each Java replica, 500 MB for databases, broker and gateway, and one replica more
    // during the update
    int instances = 5 - off.size()
    int needed = 500 + 320 * (instances * replicas + 1)
    if ((production.memory_mb as int) < needed) {
        error "${environment} needs about ${needed} MB and Docker has ${production.memory_mb} MB available. " +
              'Remove the stacks that are not in use (docker stack ls), for example the one of the canary'
    }
    def variables = SERVICES.collect { "${IMAGE_VARIABLES[it]}=${production["${it}.image"]}" }
    off.each { variables << "${it.substring(4).toUpperCase()}_REPLICAS=0" }
    withEnv(variables) { withRegistry { bash("./environment.sh up ${environment}") } }
    note "${environment}: created with the versions of production"
    return state(environment)
}

// The Broker must know what really runs in the environment, also when it was not deployed by a promotion
def syncBroker(String environment, Map running) {
    ci.withPactBroker {
        SERVICES.each { service ->
            def commit = running["${service}.commit"]
            if (!commit) {
                error "${service} runs ${running["${service}.image"]} in ${environment}, which has no commit: " +
                      'the contracts can only be checked with images of the CI'
            }
            (service == 'lms-books' ? ['lms-books', 'lms-books-query'] : [service]).each {
                ci.pactCli("record-deployment --pacticipant ${it} --version ${commit} --environment ${environment}")
            }
        }
    }
}

def checkContracts(String environment) {
    try {
        ci.canIDeploy(environment)
    } catch (e) {
        note "${environment}: **refused by the contracts** (can-i-deploy), nothing was changed"
        throw e
    }
    note "${environment}: contracts compatible with what runs there"
}

// Development and Staging: smoke tests. Production: post-deploy validation (the suites of #46), on every replica.
def test(String environment, String label, String commit, String failure = '') {
    try {
        def replicas = bashOutput("./replica-probe.sh up ${environment} ${env.SERVICE}").readLines().findAll { it.contains('=') }
        def options = [environment: label, service: env.SERVICE, serviceUrl: replicas, expectedCommit: commit,
                       gatewayUrl: "http://127.0.0.1:${GATEWAY_PORTS[environment]}", injectFailure: failure ?: 'none']
        if (environment == 'production') {
            ci.postDeployValidation(options + [probeCount: 4, maxLatencyMs: 2000])
        } else {
            ci.smokeTest(options)
        }
    } finally {
        bash("./replica-probe.sh down ${environment}")
    }
}

def restore(String environment, Map previous) {
    if (previous.image.contains(env.CANDIDATE_REF.substring(env.CANDIDATE_REF.indexOf('@')))) {
        note "${environment}: it already ran this version, so there is no previous one to go back to"
        return
    }
    try {
        withRegistry { bash("./environment.sh rollback ${environment} ${env.SERVICE} ${previous.image}") }
        test(environment, "${environment}-restored", previous.commit)
    } catch (e) {
        note "${environment}: **`${shortCommit(previous.commit)}` not confirmed after going back**, check the environment"
        throw e
    }
    note "${environment}: back to `${shortCommit(previous.commit)}`, tested"
}

// ------------------------------------------------------------------------------------------- approval (3.2)

// Who started the pipeline. For a push there is no Jenkins user: the author of the commit. The global property
// LMS_NOTIFY_EMAIL is the fallback. The addresses are never written in the log.
def recipients() {
    def to = emailextrecipients([requestor()])
    if (!to) {
        def author = ci.runOut("git log -1 --format=${isUnix() ? '%' : '%%'}ae ${env.DEPLOY_COMMIT}")
        to = author.contains('@') && !author.endsWith('noreply.github.com') ? author : (env.LMS_NOTIFY_EMAIL ?: '')
    }
    if (!to) { error 'Nobody to notify: set the e-mail of your Jenkins user or the global property LMS_NOTIFY_EMAIL' }
    return to
}

def stagingUrl() { return env.LMS_STAGING_URL ?: "http://localhost:${GATEWAY_PORTS.staging}" }

// The step fails when the message is not accepted by the server: without a notification there is no approval to wait for
def notifyApprover(String minutes) {
    try {
        sendNotification(minutes)
    } catch (e) {
        note 'Notification **not sent**: there is no approval without it, so production does not change'
        currentBuild.description = "${env.CANDIDATE_TAG}: notification not sent"
        throw e
    }
    note "Notification sent with the link to Staging (${stagingUrl()})"
}

def sendNotification(String minutes) {
    mail to: recipients(), subject: "[LMS] ${env.SERVICE} ${env.CANDIDATE_TAG} waits for your approval", body: """\
${env.SERVICE} ${env.CANDIDATE_TAG} is in Staging and passed its tests. Production still runs the previous version.

Try it in Staging:   ${stagingUrl()}/swagger-ui/index.html
Approve or reject:   ${env.BUILD_URL}input/

Image:     ${env.CANDIDATE_REF}
Commit:    ${env.DEPLOY_COMMIT}
Pipeline:  ${env.BUILD_URL}

Without an answer in ${minutes} minutes the promotion expires and production does not change.
"""
}

// Waits for the decision, with no agent in use. Everything that is not an explicit approval leaves production as it is.
def waitForDecision(String minutes) {
    String decision = 'expired', by = '', comment = ''
    def options = [id: 'Production', message: "Promote ${env.SERVICE} ${env.CANDIDATE_TAG} to production?", ok: 'Confirm',
                   submitterParameter: 'BY',
                   parameters: [choice(name: 'DECISION', choices: ['reject', 'approve'], description: "Staging: ${stagingUrl()}"),
                                string(name: 'COMMENT', defaultValue: '', description: 'Reason (kept in the record)')]]
    if (env.LMS_APPROVERS) { options.submitter = env.LMS_APPROVERS }
    long start = currentBuild.duration
    try {
        timeout(time: minutes as int, unit: 'MINUTES') {
            def answer = input(options)
            decision = answer.DECISION == 'approve' ? 'approved' : 'rejected'
            by = answer.BY
            comment = answer.COMMENT.replaceAll(/[\r\n`|]+/, ' ').trim()
        }
    } catch (org.jenkinsci.plugins.workflow.steps.FlowInterruptedException e) {
        // The end of the time, or the button Abort (of the question or of the build). The sandbox does not give the
        // cause to the script: the time tells them apart, and the log of the build says who aborted
        if (currentBuild.duration - start < (minutes as int) * 60000L) {
            decision = 'rejected'
            comment = 'aborted, without the form (the log says by whom)'
        }
    }
    env.DECISION = decision
    // Production only accepts the image that was approved, not "an approval"
    if (decision == 'approved') { env.APPROVED_REF = env.CANDIDATE_REF }
    long waited = (currentBuild.duration - start).intdiv(1000)
    note "Decision: **${decision}**" + (by ? " by `${by}`" : '') + " after ${waited} s" + (comment ? ": ${comment}" : '')
    currentBuild.description = "${env.CANDIDATE_TAG}: ${decision}" + (by ? " by ${by}" : '')
    if (decision != 'approved') { currentBuild.result = 'ABORTED' }
}

def requireApproval() {
    if (!env.APPROVED_REF || env.APPROVED_REF != env.CANDIDATE_REF) {
        note 'production: **refused**, this image has no approval'
        currentBuild.description = "${env.CANDIDATE_TAG}: refused, not approved"
        error "Production refused: ${env.CANDIDATE_REF} was not approved in this build"
    }
}

def removeStaging() {
    if (env.CREATED_STAGING == 'yes') {
        lock(resource: 'lms-environments') { bash('./environment.sh down staging') }
        env.CREATED_STAGING = 'no'
    }
}

// ------------------------------------------------------------------------------------------- record of the promotion

def note(String text) {
    notes += "- ${new Date().format('yyyy-MM-dd HH:mm:ss z')} ${text}\n"
    echo ">>> ${text}"
}

def archiveRecord() {
    writeFile file: 'promotion.md', encoding: 'UTF-8', text: "# ${env.SERVICE}, ${env.JOB_NAME} #${env.BUILD_NUMBER}: " +
        "${currentBuild.currentResult}\n\n${notes ?: '- nothing done'}\n"
    archiveArtifacts artifacts: 'promotion.md'
}

// ------------------------------------------------------------------------------------------- helpers

def shortCommit(String commit) { return commit ? commit.take(7) : '?' }

def parse(String text) {
    def values = [:]
    text.readLines().each { line ->
        int i = line.indexOf('=')
        if (i > 0) { values[line.substring(0, i)] = line.substring(i + 1).trim() }
    }
    return values
}

def state(String environment) { return parse(bashOutput("../promotion/environment-state.sh ${environment}")) }

// Login only for the commands that pull images, in a configuration folder of this build
def withRegistry(Closure body) {
    ci.withDockerConfig {
        withCredentials([usernamePassword(credentialsId: env.REGISTRY_CREDENTIALS_ID ?: 'ghcr-credentials',
                usernameVariable: 'REG_USR', passwordVariable: 'REG_PSW')]) {
            bash("printf %s \"\$REG_PSW\" | docker login ${env.REGISTRY ?: 'ghcr.io'} -u \"\$REG_USR\" --password-stdin")
        }
        body()
    }
}

def bashOutput(String command) {
    bash("${command} > .out.txt")
    return readFile('Projeto_2/infra/environments/.out.txt')
}

// Through a file, like the job of the environments: no quoting differences between sh and bat
def bash(String command) {
    dir('Projeto_2/infra/environments') {
        writeFile file: '.run.sh', text: "set -euo pipefail\n${command}\n"
        if (isUnix()) {
            sh 'bash .run.sh'
        } else {
            bat "@\"${env.GIT_BASH ?: 'C:\\Program Files\\Git\\bin\\bash.exe'}\" .run.sh"
        }
    }
}

return this
