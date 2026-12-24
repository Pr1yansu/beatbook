// Beatbook's build pipeline: the checks a developer runs, then images, then the free host is told to deploy.
// Locally (see infra/jenkins/compose.yaml) Jenkins reads the code from /src. With a Git repository, it checks it out.
pipeline {
  agent any
  options {
    timestamps()
    timeout(time: 40, unit: 'MINUTES')
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '20'))
  }
  environment {
    CI = 'true'
    NEXT_TELEMETRY_DISABLED = '1'
  }
  stages {
    stage('Get the code') {
      steps {
        sh '''
          if [ -d /src ] && [ ! -d .git ]; then
            rsync -a --delete \
              --exclude .git --exclude node_modules --exclude .next --exclude target --exclude build \
              --exclude .dart_tool --exclude .gradle --exclude .env --exclude key.properties --exclude '*.jks' \
              /src/ ./
          fi
        '''
      }
    }
    stage('Check') {
      parallel {
        // Starts a real Postgres next to Jenkins, through Testcontainers.
        stage('API') {
          steps { dir('apps/api') { sh 'sh ./mvnw -B -ntp verify' } }
          post { always { junit 'apps/api/target/surefire-reports/*.xml' } }
        }
        stage('Web') {
          steps {
            dir('apps/web') {
              sh 'npm ci --no-audit --no-fund'
              sh 'npm run lint'
              sh 'npm run typecheck'
            }
          }
        }
        stage('Secrets in the code') {
          steps { sh 'gitleaks dir . --no-banner --redact --exit-code 1' }
        }
        stage('Packages with known holes') {
          steps { dir('apps/web') { sh 'npm audit --package-lock-only --omit=dev --audit-level=high' } }
        }
      }
    }
    stage('Images') {
      steps {
        sh 'docker build -t beatbook-api:$BUILD_NUMBER -t beatbook-api:latest apps/api'
        sh 'docker build -t beatbook-web:$BUILD_NUMBER -t beatbook-web:latest apps/web'
      }
    }
    // Render builds the same Dockerfile again on its side. Vercel follows the main branch by itself.
    stage('Deploy') {
      when { expression { env.RENDER_DEPLOY_HOOK?.trim() } }
      steps { sh 'curl -fsS -X POST "$RENDER_DEPLOY_HOOK" -o /dev/null' }
    }
  }
}
