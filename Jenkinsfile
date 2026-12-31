pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    options {
        disableConcurrentBuilds()
    }

    environment {
        JAVA_HOME = '/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home'
        PATH = "/opt/homebrew/opt/openjdk/bin:/opt/homebrew/bin:${env.PATH}"
    }

    stages {
        stage('Build') {
            steps {
                sh 'java -version'
                sh 'mvn -v'
                sh 'mvn -B clean package -DskipTests'
            }
        }

        stage('Unit Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Integration Test') {
            steps {
                sh "mvn -B verify -DskipUnitTests=true '-Dit.test=*IT'"
            }
            post {
                always {
                    junit 'target/failsafe-reports/TEST-*IT.xml'
                }
            }
        }

        stage('E2E Test') {
            steps {
                sh "mvn -B verify -DskipUnitTests=true '-Dit.test=*E2E'"
            }
            post {
                always {
                    junit 'target/failsafe-reports/TEST-*E2E.xml'
                }
            }
        }
    }

    post {
        success {
            echo 'Tüm aşamalar başarılı.'
        }
        failure {
            echo 'Pipeline başarısız oldu. Hatalı aşamadan sonraki aşamalar çalıştırılmadı.'
        }
    }
}