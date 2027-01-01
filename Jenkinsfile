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
        OLLAMA_MODEL = 'qwen2.5:3b'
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

        stage('AI Agent Test') {
            options {
                timeout(time: 15, unit: 'MINUTES')
            }
            steps {
                sh 'curl -sf http://localhost:11434/api/tags > /dev/null || { echo "Ollama çalışmıyor. Ollama uygulamasını açın."; exit 1; }'
                sh 'mvn -B verify -DskipUnitTests=true -Dit.test=GeneralTestAgent -Dollama.model=$OLLAMA_MODEL'
                script {
                    if (fileExists('target/ai-agent/UNSTABLE')) {
                        unstable('AI ajanı incelenmesi gereken bulgular buldu. Ayrıntılar: report.md')
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/failsafe-reports/TEST-*GeneralTestAgent.xml'
                    archiveArtifacts artifacts: 'target/ai-agent/*.md', allowEmptyArchive: true
                }
            }
        }

        stage('AI Security Test') {
            options {
                timeout(time: 10, unit: 'MINUTES')
            }
            steps {
                sh 'curl -sf http://localhost:11434/api/tags > /dev/null || { echo "Ollama çalışmıyor. Ollama uygulamasını açın."; exit 1; }'
                sh 'mvn -B verify -DskipUnitTests=true -Dit.test=SecurityTestAgent -Dollama.model=$OLLAMA_MODEL'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/failsafe-reports/TEST-*SecurityTestAgent.xml'
                    archiveArtifacts artifacts: 'target/ai-agent/guvenlik/*.md', allowEmptyArchive: true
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
        unstable {
            echo 'Uygulama deploy edildi ama AI ajanının incelenmesi gereken bulguları var. report.md dosyasına bakın.'
        }
        failure {
            echo 'Pipeline başarısız oldu. Hatalı aşamadan sonraki aşamalar çalıştırılmadı, deploy yapılmadı.'
        }
    }
}