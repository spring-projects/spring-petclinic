// =====================================================================
// spring-petclinic CI pipeline — OPS-7
// Build & Test → SonarQube → Quality Gate → Nexus (sadece main)
// =====================================================================
pipeline {

    // "maven" etiketli işçide çalış (controller'ın executor'ı 0 — OPS-4)
    agent { label 'maven' }

    options {
        timestamps()                                    // log satırlarına saat (Timestamper)
        timeout(time: 30, unit: 'MINUTES')              // takılan build sonsuza kadar sürmesin
        buildDiscarder(logRotator(numToKeepStr: '10'))  // son 10 build'i tut, disk dolmasın
        disableConcurrentBuilds()                       // aynı branch'te aynı anda tek build (RAM)
    }

    stages {

        // ① Derle + testleri çalıştır + JaCoCo kapsam raporu üret
        stage('Build & Test') {
            steps {
                // -B: batch mode (renkli/etkileşimli çıktı yok, log temiz)
                // verify: compile → test → package → checkstyle/format/jacoco kontrolleri
                sh './mvnw -B clean verify'
            }
            post {
                always {
                    // Test sonuçlarını Jenkins'e göster (kaç test, hangisi patladı)
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        // ② Kodu SonarQube'e analiz için gönder
        stage('SonarQube Analizi') {
            steps {
                // 'sonarqube' = Manage Jenkins → System'de verdiğimiz isim.
                // Sunucu adresini ve token'ı (sonar-token) ortam değişkeni olarak verir.
                withSonarQubeEnv('sonarqube') {
                    sh '''./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                          -Dsonar.projectKey=spring-petclinic \
                          -Dsonar.projectName=spring-petclinic'''
                }
            }
        }

        // ③ SonarQube'ün kararını bekle: KALDIysa pipeline burada durur
        stage('Quality Gate') {
            steps {
                // Sonucu webhook getirir (OPS-5). 5 dk içinde gelmezse hata.
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        // ④ Jar'ı Nexus'a yükle — SADECE main branch'inde
        stage("Nexus'a Yukle") {
            // Branch'teki kod henüz review edilmedi → depoya sadece main'deki kod gider
            when { branch 'main' }
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-deployer',
                                                  usernameVariable: 'NX_USER',
                                                  passwordVariable: 'NX_PASS')]) {
                    // -s ci/settings.xml: şifreyi NX_USER/NX_PASS'tan okuyan ayar dosyası
                    // -DskipTests: testler ① numaralı stage'de zaten geçti
                    sh './mvnw -B deploy -DskipTests -s ci/settings.xml'
                }
            }
        }
    }

    post {
        success { echo '✅ Pipeline basarili' }
        failure { echo '❌ Pipeline basarisiz — hangi stage kirmizi, ona bak' }
        always  { cleanWs() }   // çalışma klasörünü temizle (Workspace Cleanup)
    }
}
