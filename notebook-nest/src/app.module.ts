import { existsSync } from 'node:fs';
import { Module } from '@nestjs/common';
import { DrizzleModule } from '@nestjs/drizzle';
import { drizzle } from 'drizzle-orm/node-postgres';
import { migrate } from 'drizzle-orm/node-postgres/migrator';
import { cert, getApps, initializeApp } from 'firebase-admin/app';
import { AppController } from './app.controller.js';
import { AppService } from './app.service.js';
import { NotesModule } from './notes/notes.module.js';

// Load notebook-nest/.env into process.env when the file exists.
// On a host without a .env file, the variables are expected to be set already.
if (existsSync('.env')) {
  process.loadEnvFile();
}

const projectId = process.env.FIREBASE_PROJECT_ID;
const clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
const privateKey = process.env.FIREBASE_PRIVATE_KEY;

// Crash on startup instead of failing later when someone logs in.
if (!projectId || !clientEmail || !privateKey) {
  throw new Error('Firebase config missing');
}

// Start Firebase Admin once, so the API can verify ID tokens.
// The private key is stored on one line in .env, so turn each "\n" back into a real line break.
if (getApps().length === 0) {
  initializeApp({
    credential: cert({
      projectId,
      clientEmail,
      privateKey: privateKey.replace(/\\n/g, '\n'),
    }),
  });
}

const databaseUrl = process.env.DATABASE_URL;

// Same rule as Firebase: crash on startup if the database can't be reached at all.
if (!databaseUrl) {
  throw new Error('Database config missing');
}

@Module({
  imports: [
    // Connect to Postgres and apply any pending migrations from ./drizzle before the API
    // accepts requests, so the notes table always matches src/db/schema.ts.
    DrizzleModule.forRootAsync({
      useFactory: async () => {
        const db = drizzle({ connection: databaseUrl });
        await migrate(db, { migrationsFolder: './drizzle' });
        return { db };
      },
    }),
    NotesModule,
  ],
  controllers: [AppController],
  providers: [AppService],
})
export class AppModule {}
