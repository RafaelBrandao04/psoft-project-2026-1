// .Jenkinsfile_common.groovy
// Bridge module delegating to deploy/jenkins-deploy.groovy
// Paths below are relative to the current directory: load this file from inside
// dir('Projeto_1') (as the .Jenkinsfile* pipelines do) so deploy/ resolves correctly.

def getModule() {
    return load('deploy/jenkins-deploy.groovy')
}

def parseProperties(String path) {
    return getModule().parseProperties(path)
}

def getEnvConfig(String targetEnv) {
    def cfg = getModule().settings(targetEnv)
    return [
        port: cfg.appPort,
        dir: "/opt/psoft-g1/${targetEnv.toLowerCase()}",
        profile: targetEnv.toLowerCase()
    ]
}

def getSshConfig(String targetEnv = 'dev') {
    return getModule().settings(targetEnv)
}

def deploy(String targetEnv) {
    return getModule().call(targetEnv)
}

def recheck(String targetEnv) {
    return getModule().recheck(targetEnv)
}

def call(String targetEnv) {
    return getModule().call(targetEnv)
}

return this
