import { Module } from '@nestjs/common';
import { cert, getApps, initializeApp, type ServiceAccount } from 'firebase-admin/app';
import serviceAccount from '../pocket-notebook-776e4-firebase-adminsdk-fbsvc-880452b76e.json' with { type: 'json' };
import { AppController } from './app.controller.js';
import { AppService } from './app.service.js';

// Start Firebase Admin once, using the service account key, so the API can verify ID tokens.
if (getApps().length === 0) {
  initializeApp({ credential: cert(serviceAccount as ServiceAccount) });
}

@Module({
  imports: [],
  controllers: [AppController],
  providers: [AppService],
})
export class AppModule {}
