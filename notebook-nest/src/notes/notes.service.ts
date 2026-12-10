import {
  BadRequestException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectDrizzle } from '@nestjs/drizzle';
import { and, desc, eq } from 'drizzle-orm';
import type { NodePgDatabase } from 'drizzle-orm/node-postgres';
import { notes } from '../db/schema.js';
import { CreateNoteDto } from './dto/create-note.dto.js';
import { UpdateNoteDto } from './dto/update-note.dto.js';

// The columns sent back to the client. ownerId is left out on purpose.
const noteColumns = {
  id: notes.id,
  title: notes.title,
  content: notes.content,
  createdAt: notes.createdAt,
  updatedAt: notes.updatedAt,
};

export type NoteResponse = {
  id: string;
  title: string;
  content: string;
  createdAt: Date;
  updatedAt: Date;
};

// Every query filters by ownerId, so a note that belongs to someone else
// is never found and the caller gets a 404, the same as a missing note.
@Injectable()
export class NotesService {
  constructor(@InjectDrizzle() private readonly db: NodePgDatabase) {}

  async create(ownerId: string, dto: CreateNoteDto): Promise<NoteResponse> {
    const title = dto.title ?? '';
    const content = dto.content ?? '';
    // Whitespace-only counts as empty.
    if (title.trim() === '' && content.trim() === '') {
      throw new BadRequestException('A note needs a title or content');
    }
    const [note] = await this.db
      .insert(notes)
      .values({ ownerId, title, content })
      .returning(noteColumns);
    return note;
  }

  findAll(ownerId: string): Promise<NoteResponse[]> {
    return this.db
      .select(noteColumns)
      .from(notes)
      .where(eq(notes.ownerId, ownerId))
      .orderBy(desc(notes.createdAt));
  }

  async findOne(ownerId: string, id: string): Promise<NoteResponse> {
    const [note] = await this.db
      .select(noteColumns)
      .from(notes)
      .where(and(eq(notes.id, id), eq(notes.ownerId, ownerId)));
    if (!note) throw new NotFoundException('Note not found');
    return note;
  }

  async update(
    ownerId: string,
    id: string,
    dto: UpdateNoteDto,
  ): Promise<NoteResponse> {
    if (dto.title === undefined && dto.content === undefined) {
      throw new BadRequestException('Nothing to update');
    }
    // One UPDATE ... WHERE id AND owner, so a note deleted at the same moment
    // can't be brought back. No row returned means not found (or not yours).
    const [note] = await this.db
      .update(notes)
      .set({ title: dto.title, content: dto.content })
      .where(and(eq(notes.id, id), eq(notes.ownerId, ownerId)))
      .returning(noteColumns);
    if (!note) throw new NotFoundException('Note not found');
    return note;
  }

  async remove(ownerId: string, id: string): Promise<NoteResponse> {
    const [note] = await this.db
      .delete(notes)
      .where(and(eq(notes.id, id), eq(notes.ownerId, ownerId)))
      .returning(noteColumns);
    if (!note) throw new NotFoundException('Note not found');
    return note;
  }
}
