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
                sh 'mvn -B clean package -DskipUnitTests=true'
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

        stage('Deploy') {
            steps {
                archiveArtifacts artifacts: 'target/rentix-1.0-SNAPSHOT.jar', fingerprint: true
                sh 'bash scripts/deploy.sh'
            }
        }
    }

    post {
        success {
            echo 'Tüm aşamalar başarılı. Uygulama http://localhost:9090 adresinde çalışıyor.'
        }
        failure {
            echo 'Pipeline başarısız oldu. Hatalı aşamadan sonraki aşamalar çalıştırılmadı, deploy yapılmadı.'
        }
    }
}