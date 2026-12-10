import { IsString, ValidateIf } from 'class-validator';

// Body of POST /notes. Both fields may be left out, but if sent they must be strings.
// ValidateIf (instead of IsOptional) makes null fail IsString instead of slipping through.
// The "at least one non-empty" rule is checked in NotesService.create.
export class CreateNoteDto {
  @ValidateIf((_, value) => value !== undefined)
  @IsString()
  title?: string;

  @ValidateIf((_, value) => value !== undefined)
  @IsString()
  content?: string;
}
