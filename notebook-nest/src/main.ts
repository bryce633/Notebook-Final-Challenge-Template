import { NestFactory } from '@nestjs/core';
import { AppModule } from './app.module.js';

async function bootstrap() {
  const app = await NestFactory.create(AppModule);
  // Let the Next.js web app (a different origin/port) call this API from the browser.
  app.enableCors({ origin: ['http://localhost:3000', 'http://localhost:3002'] });
  await app.listen(process.env.PORT ?? 3000);
}
await bootstrap();
