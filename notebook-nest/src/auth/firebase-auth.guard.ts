import { CanActivate, ExecutionContext, Injectable, UnauthorizedException } from '@nestjs/common';
import type { Request } from 'express';
import { getAuth, type DecodedIdToken } from 'firebase-admin/auth';

// A request that has passed the guard: `user` holds the verified Firebase token.
export interface AuthenticatedRequest extends Request {
  user: DecodedIdToken;
}

// Reusable guard: add @UseGuards(FirebaseAuthGuard) to any route that needs a signed-in user.
@Injectable()
export class FirebaseAuthGuard implements CanActivate {
  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const header = request.headers.authorization;

    // Expect "Authorization: Bearer <Firebase ID token>".
    if (!header || !header.startsWith('Bearer ')) {
      throw new UnauthorizedException('Missing Firebase ID token');
    }

    const token = header.slice('Bearer '.length).trim();
    if (!token) {
      throw new UnauthorizedException('Missing Firebase ID token');
    }

    try {
      // Checks the signature, that it was issued for this Firebase project, and that it hasn't expired.
      request.user = await getAuth().verifyIdToken(token);
      return true;
    } catch {
      throw new UnauthorizedException('Invalid or expired Firebase ID token');
    }
  }
}
