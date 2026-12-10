import { ValidationPipe } from '@nestjs/common';
import { NestFactory } from '@nestjs/core';
import { AppModule } from './app.module.js';

async function bootstrap() {
  const app = await NestFactory.create(AppModule);
  // Check every request body against its DTO (400 if invalid).
  // whitelist drops fields the DTO doesn't declare, such as ownerId or id.
  app.useGlobalPipes(new ValidationPipe({ whitelist: true }));
  // Let the Next.js web app (a different origin/port) call this API from the browser.
  app.enableCors({ origin: ['http://localhost:3000', 'http://localhost:3002'] });
  await app.listen(process.env.PORT ?? 3000);
}
await bootstrap();
