import { Controller, Get, Req, UseGuards } from '@nestjs/common';
import { AppService } from './app.service.js';
import { FirebaseAuthGuard, type AuthenticatedRequest } from './auth/firebase-auth.guard.js';

@Controller()
export class AppController {
  constructor(private readonly appService: AppService) {}

  @Get()
  getHello(): string {
    return this.appService.getHello();
  }

  // Temporary protected route to check that authentication works.
  @Get('authed')
  @UseGuards(FirebaseAuthGuard)
  getAuthed(@Req() request: AuthenticatedRequest): string {
    return `Hello ${request.user.email ?? request.user.uid}`;
  }
}
