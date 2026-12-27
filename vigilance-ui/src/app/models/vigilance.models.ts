export type Severity = 'MILD' | 'MODERATE' | 'SEVERE' | 'LIFE_THREATENING';
export type Outcome = 'RECOVERED' | 'RECOVERING' | 'NOT_RECOVERED' | 'FATAL' | 'UNKNOWN';
export type DocCategory = 'monograph' | 'sop' | 'guideline';

export interface Drug {
  id?: number;
  name: string;
  activeIngredient: string;
  therapeuticClass: string;
  manufacturer: string;
}

export interface AdverseEventReport {
  id: number;
  caseReference: string;
  reaction: string;
  description: string;
  severity: Severity;
  outcome: Outcome;
  patientAge: number | null;
  patientSex: string;
  reportDate: string;
  reporterRole: string;
  drug: Drug;
}

export interface AdverseEventReportRequest {
  caseReference: string;
  reaction: string;
  description: string;
  severity: Severity;
  outcome: Outcome;
  patientAge: number | null;
  patientSex: string;
  reportDate: string;
  reporterRole: string;
  drugId: number;
}

export interface ChatResponse {
  conversationId: string;
  answer: string;
  toolsUsed?: string[];
}

export interface MessageHistoryItem {
  role: string;
  content: string;
}

export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
  sources: string[];
  toolsUsed: string[];
  timestamp: string;
}

export interface ConversationSummary {
  id: string;
  title: string;
  updatedAt: string;
}

export interface IndexedDocument {
  filename: string;
  type: string;
  origin: string;
  category?: DocCategory;
  chunks: number;
  indexedAt: string;
}

export interface UploadResult {
  filename: string;
  category: DocCategory;
  chunksAdded: number;
  status: string;
  indexedAt: string;
}
