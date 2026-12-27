import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, of } from 'rxjs';
import {
  AdverseEventReport,
  AdverseEventReportRequest,
  ChatResponse,
  DocCategory,
  Drug,
  IndexedDocument,
  MessageHistoryItem,
  Severity,
  UploadResult
} from '../models/vigilance.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly agentUrl = 'http://localhost:8080/api';
  private readonly dataUrl = 'http://localhost:9090/api';
  private readonly ragUrl = 'http://localhost:9091/api';

  constructor(private readonly http: HttpClient) {}

  // Live service health checks
  checkAgentHealth(): Observable<boolean> {
    return this.http.get(`${this.agentUrl}/chat/health`).pipe(map(() => true), catchError(() => of(false)));
  }

  checkDataHealth(): Observable<boolean> {
    return this.http.get(`${this.dataUrl}/drugs`).pipe(map(() => true), catchError(() => of(false)));
  }

  checkRagHealth(): Observable<boolean> {
    return this.http.get(`${this.ragUrl}/documents`).pipe(map(() => true), catchError(() => of(false)));
  }

  // MS1 — Agent Client (8080)
  sendChat(message: string, conversationId?: string): Observable<ChatResponse> {
    const body = conversationId ? { message, conversationId } : { message };
    return this.http.post<ChatResponse>(`${this.agentUrl}/chat`, body);
  }

  getHistory(conversationId: string): Observable<MessageHistoryItem[]> {
    return this.http.get<MessageHistoryItem[]>(`${this.agentUrl}/chat/${encodeURIComponent(conversationId)}/history`);
  }

  clearConversation(conversationId: string): Observable<void> {
    return this.http.delete<void>(`${this.agentUrl}/chat/${encodeURIComponent(conversationId)}`);
  }

  // MS2 — Drugs CRUD (9090)
  getDrugs(): Observable<Drug[]> {
    return this.http.get<Drug[]>(`${this.dataUrl}/drugs`);
  }

  createDrug(drug: Drug): Observable<Drug> {
    return this.http.post<Drug>(`${this.dataUrl}/drugs`, drug);
  }

  updateDrug(id: number, drug: Drug): Observable<Drug> {
    return this.http.put<Drug>(`${this.dataUrl}/drugs/${id}`, drug);
  }

  deleteDrug(id: number): Observable<void> {
    return this.http.delete<void>(`${this.dataUrl}/drugs/${id}`);
  }

  // MS2 — Adverse Event Reports CRUD (9090)
  getReports(severity?: Severity | 'ALL'): Observable<AdverseEventReport[]> {
    let params = new HttpParams();
    if (severity && severity !== 'ALL') {
      params = params.set('severity', severity);
    }
    return this.http.get<AdverseEventReport[]>(`${this.dataUrl}/reports`, { params });
  }

  createReport(payload: AdverseEventReportRequest): Observable<AdverseEventReport> {
    return this.http.post<AdverseEventReport>(`${this.dataUrl}/reports`, payload);
  }

  updateReport(id: number, payload: AdverseEventReportRequest): Observable<AdverseEventReport> {
    return this.http.put<AdverseEventReport>(`${this.dataUrl}/reports/${id}`, payload);
  }

  deleteReport(id: number): Observable<void> {
    return this.http.delete<void>(`${this.dataUrl}/reports/${id}`);
  }

  // MS3 — RAG Knowledge Base (9091)
  getDocuments(): Observable<IndexedDocument[]> {
    return this.http.get<IndexedDocument[]>(`${this.ragUrl}/documents`);
  }

  uploadDocument(file: File, category: DocCategory = 'guideline'): Observable<UploadResult> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('category', category);
    return this.http.post<UploadResult>(`${this.ragUrl}/documents/upload`, formData);
  }
}
