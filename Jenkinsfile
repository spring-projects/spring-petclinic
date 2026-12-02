// =====================================================================
// spring-petclinic CI/CD pipeline — OPS-7 + OPS-8
// Kontroller (paralel) → SonarQube → Quality Gate → Nexus → Deploy → Sağlık
// Sağlık kontrolü başarısız olursa otomatik ROLLBACK (post { failure })
// =====================================================================
pipeline {

    agent { label 'maven' }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
        disableConcurrentBuilds()
    }

    environment {
        // Agent'taki deploy klasörü (compose: app_releases volume)
        DEPLOY_DIR = '/deploy'
        // petclinic container'ının sağlık adresi (servis adı — localhost değil!)
        HEALTH_URL = 'http://petclinic:8080/actuator/health'
    }

    stages {

        // ⓪ Sürüm etiketi: build no + commit → hangi jar hangi koddan geldi?
        stage('Surum') {
            steps {
                script {
                    env.APP_VERSION = "${env.BUILD_NUMBER}-${sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()}"
                    currentBuild.displayName = "#${env.BUILD_NUMBER} (${env.APP_VERSION})"
                }
                echo "Surum: ${env.APP_VERSION}"
            }
        }

        // ① İki kontrol AYNI ANDA çalışır → pipeline kısalır
        stage('Kalite Kontrolleri') {
            parallel {
                stage('Unit Test + Kapsam') {
                    steps {
                        // Stil kontrollerini burada atla: diğer kolda zaten çalışıyor
                        sh './mvnw -B verify -Dcheckstyle.skip -Dspring-javaformat.skip=true'
                    }
                    post {
                        always {
                            junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                        }
                    }
                }
                stage('Kod Stili') {
                    steps {
                        // validate fazı: spring-javaformat + nohttp checkstyle
                        sh './mvnw -B validate'
                    }
                }
            }
        }

        stage('SonarQube Analizi') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh '''./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                          -Dsonar.projectKey=spring-petclinic \
                          -Dsonar.projectName=spring-petclinic'''
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage("Nexus'a Yukle") {
            when { branch 'main' }
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-deployer',
                                                  usernameVariable: 'NX_USER',
                                                  passwordVariable: 'NX_PASS')]) {
                    sh './mvnw -B deploy -DskipTests -Dcheckstyle.skip -Dspring-javaformat.skip=true -s ci/settings.xml'
                }
            }
        }

        // ⑤ Deploy: yeni jar'ı releases/'e koy, current.jar kısayolunu ona çevir
        stage('Deploy') {
            when { branch 'main' }
            steps {
                sh '''
                    set -e
                    mkdir -p "$DEPLOY_DIR/releases"

                    # Rollback için: şu an çalışan sürümü not et
                    if [ -L "$DEPLOY_DIR/current.jar" ]; then
                        readlink "$DEPLOY_DIR/current.jar" > "$DEPLOY_DIR/previous"
                        echo "Onceki surum: $(cat "$DEPLOY_DIR/previous")"
                    fi

                    cp target/spring-petclinic-*-SNAPSHOT.jar "$DEPLOY_DIR/releases/petclinic-$APP_VERSION.jar"
                    ln -sfn "releases/petclinic-$APP_VERSION.jar" "$DEPLOY_DIR/current.jar"
                    date +%s > "$DEPLOY_DIR/restart"     # run.sh bunu görüp yeniden başlatır
                    echo "Deploy edildi: petclinic-$APP_VERSION.jar"
                '''
                script { env.DEPLOYED = 'true' }
            }
        }

        // ⑥ Gerçekten çalışıyor mu? "Pipeline yeşil" ≠ "uygulama ayakta"
        stage('Saglik Kontrolu') {
            when { branch 'main' }
            steps {
                sh '''
                    sleep 10   # eski sürümün kapanmasına zaman tanı
                    for i in $(seq 1 24); do
                        if curl -fs "$HEALTH_URL" | grep -q '"status":"UP"'; then
                            echo "✅ Uygulama ayakta (deneme $i)"
                            exit 0
                        fi
                        echo "Bekleniyor... ($i/24)"
                        sleep 5
                    done
                    echo "❌ 2 dakikada UP olmadi"
                    exit 1
                '''
            }
        }
    }

    post {
        success { echo "✅ Pipeline basarili — surum ${env.APP_VERSION}" }
        failure {
            echo '❌ Pipeline basarisiz — hangi stage kirmizi, ona bak'
            script {
                // Sadece deploy GERÇEKTEN yapıldıysa geri al
                if (env.DEPLOYED == 'true') {
                    echo '🔁 ROLLBACK: onceki surume donuluyor'
                    sh '''
                        if [ -f "$DEPLOY_DIR/previous" ]; then
                            ln -sfn "$(cat "$DEPLOY_DIR/previous")" "$DEPLOY_DIR/current.jar"
                            date +%s > "$DEPLOY_DIR/restart"
                            echo "Geri donuldu: $(cat "$DEPLOY_DIR/previous")"
                        else
                            echo "Onceki surum yok (ilk deploy) — rollback yapilamadi"
                        fi
                    '''
                }
            }
        }
        always { cleanWs() }
    }
}
