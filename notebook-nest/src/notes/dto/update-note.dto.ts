import { IsString, ValidateIf } from 'class-validator';

// Body of PATCH /notes/:id. Send only the fields that change.
// An empty body is rejected in NotesService.update.
export class UpdateNoteDto {
  @ValidateIf((_, value) => value !== undefined)
  @IsString()
  title?: string;

  @ValidateIf((_, value) => value !== undefined)
  @IsString()
  content?: string;
}
