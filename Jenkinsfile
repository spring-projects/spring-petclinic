pipeline {
  agent any

  stages {
    stage('Build and test') {
      steps {
        sh './mvnw -B -ntp clean verify'
      }
    }

    stage('Build container image') {
      steps {
        sh './mvnw -B -ntp -DskipTests -Dspring-boot.build-image.imageName=spring-petclinic:${BUILD_NUMBER} spring-boot:build-image'
      }
    }
  }

  post {
    always {
      junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
      archiveArtifacts allowEmptyArchive: true, artifacts: 'target/*.jar', fingerprint: true
    }
  }
}
