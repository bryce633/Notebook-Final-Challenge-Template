import {
  Body,
  Controller,
  Delete,
  Get,
  HttpStatus,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
  Req,
  UseGuards,
} from '@nestjs/common';
import {
  type AuthenticatedRequest,
  FirebaseAuthGuard,
} from '../auth/firebase-auth.guard.js';
import { CreateNoteDto } from './dto/create-note.dto.js';
import { UpdateNoteDto } from './dto/update-note.dto.js';
import { NotesService } from './notes.service.js';

// An :id that isn't a UUID is answered like a missing note: 404.
const noteId = new ParseUUIDPipe({ errorHttpStatusCode: HttpStatus.NOT_FOUND });

// Every route needs a valid Firebase ID token (401 otherwise).
// The owner is always the signed-in user's UID, never a value from the body.
@Controller('notes')
@UseGuards(FirebaseAuthGuard)
export class NotesController {
  constructor(private readonly notesService: NotesService) {}

  // 201 Created (Nest's default for POST)
  @Post()
  create(@Req() request: AuthenticatedRequest, @Body() dto: CreateNoteDto) {
    return this.notesService.create(request.user.uid, dto);
  }

  @Get()
  findAll(@Req() request: AuthenticatedRequest) {
    return this.notesService.findAll(request.user.uid);
  }

  @Get(':id')
  findOne(
    @Req() request: AuthenticatedRequest,
    @Param('id', noteId) id: string,
  ) {
    return this.notesService.findOne(request.user.uid, id);
  }

  @Patch(':id')
  update(
    @Req() request: AuthenticatedRequest,
    @Param('id', noteId) id: string,
    @Body() dto: UpdateNoteDto,
  ) {
    return this.notesService.update(request.user.uid, id, dto);
  }

  // 200 with the deleted note
  @Delete(':id')
  remove(
    @Req() request: AuthenticatedRequest,
    @Param('id', noteId) id: string,
  ) {
    return this.notesService.remove(request.user.uid, id);
  }
}
