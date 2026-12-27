import { ChangeDetectorRef, Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import {
  ChatMessage,
  ConversationSummary,
  DocCategory,
  IndexedDocument
} from '../../models/vigilance.models';

@Component({
  selector: 'app-chat-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="layout">
      <!-- Conversations Sidebar -->
      <aside class="card history-panel">
        <div class="panel-header">
          <h2>{{ i18n.t.conversations }}</h2>
          <button class="btn btn-primary btn-sm" (click)="newConversation()" [disabled]="sending">
            +
          </button>
        </div>

        <div class="conv-list">
          <div *ngIf="conversations.length === 0" class="muted">{{ i18n.t.noConversations }}</div>
          <div
            *ngFor="let c of conversations"
            class="conv-item"
            [class.active]="c.id === conversationId"
            (click)="selectConversation(c)"
          >
            <div class="conv-title">{{ c.title }}</div>
            <div class="conv-bottom">
              <span>{{ c.updatedAt }}</span>
              <button class="conv-del" (click)="deleteConversation(c, $event)" title="Delete">×</button>
            </div>
          </div>
        </div>
      </aside>

      <!-- Main Chat Panel -->
      <section class="card chat-panel">
        <div class="panel-header">
          <div>
            <h2>{{ i18n.t.assistantTitle }}</h2>
            <span class="session-label" *ngIf="conversationId">
              {{ i18n.t.session }}: {{ conversationId.slice(0, 8) }}...
            </span>
          </div>
          <button class="btn btn-ghost" (click)="newConversation()" [disabled]="sending">
            {{ i18n.t.newChat }}
          </button>
        </div>

        <div class="messages" #scrollBox>
          <div *ngIf="messages.length === 0" class="empty-state">
            <h3>{{ i18n.t.emptyTitle }}</h3>
            <p>{{ i18n.t.emptyDesc }}</p>
            <div class="chips">
              <button *ngFor="let p of i18n.t.quickPrompts" class="chip" (click)="usePrompt(p)">
                {{ p }}
              </button>
            </div>
          </div>

          <div *ngFor="let msg of messages; let i = index" class="msg" [class.user]="msg.role === 'user'">
            <div class="bubble">
              <div class="meta">
                <strong>{{ msg.role === 'user' ? i18n.t.you : 'VigilanceAI' }}</strong>
                <span>{{ msg.timestamp }}</span>
              </div>

              <div class="md-content" [innerHTML]="renderMarkdown(msg.content)"></div>

              <!-- Tool-call trace badges (Agentic RAG visibility) -->
              <div class="meta-row" *ngIf="msg.role === 'assistant'">
                <span class="row-label">{{ i18n.t.tools }}</span>
                <span *ngIf="msg.toolsUsed.length === 0" class="tool-pill none">
                  {{ i18n.t.noTool }}
                </span>
                <span *ngFor="let tool of msg.toolsUsed" class="tool-pill">
                  {{ tool }}
                </span>
              </div>

              <!-- Source citation badges -->
              <div class="meta-row" *ngIf="msg.sources.length > 0">
                <span class="row-label">{{ i18n.t.sources }}</span>
                <span class="source-pill" *ngFor="let s of msg.sources">{{ s }}</span>
              </div>

              <!-- Report actions -->
              <div class="msg-actions" *ngIf="msg.role === 'assistant'">
                <button class="act-btn" (click)="copyMessage(msg.content, i)">
                  {{ copiedIndex === i ? i18n.t.copied : i18n.t.copy }}
                </button>
                <button class="act-btn" (click)="exportMarkdown(msg)">
                  {{ i18n.t.exportMd }}
                </button>
                <button class="act-btn" (click)="printReport(msg)">
                  {{ i18n.t.printPdf }}
                </button>
              </div>
            </div>
          </div>

          <div *ngIf="sending" class="msg">
            <div class="bubble thinking">{{ i18n.t.thinking }}</div>
          </div>
        </div>

        <div class="alert alert-error" *ngIf="error" style="margin: 0 1rem 0.6rem;">
          {{ error }}
        </div>

        <form class="composer" (ngSubmit)="send()">
          <input
            type="text"
            [(ngModel)]="draft"
            name="draft"
            [placeholder]="i18n.t.placeholder"
            [disabled]="sending"
            autocomplete="off"
          />
          <button type="submit" class="btn btn-primary" [disabled]="sending || !draft.trim()">
            {{ sending ? i18n.t.sending : i18n.t.send }}
          </button>
        </form>
      </section>

      <!-- Knowledge Base Sidebar (MS3 — 9091) -->
      <aside class="card kb-panel">
        <div class="panel-header">
          <div>
            <h2>{{ i18n.t.kbTitle }}</h2>
            <span class="session-label">{{ i18n.t.kbSubtitle }}</span>
          </div>
        </div>

        <div class="upload-box">
          <label class="upload-label">
            <span>{{ i18n.t.uploadLabel }}</span>
            <input type="file" accept=".pdf,.txt" (change)="onFileSelected($event)" [disabled]="uploading" />
          </label>
          <label class="upload-label" style="margin-top: 0.55rem;">
            <span>{{ i18n.t.categoryLabel }}</span>
            <select [(ngModel)]="uploadCategory" name="uploadCategory" [disabled]="uploading">
              <option value="monograph">monograph</option>
              <option value="sop">sop</option>
              <option value="guideline">guideline</option>
            </select>
          </label>
          <button
            class="btn btn-primary"
            style="width: 100%; margin-top: 0.65rem;"
            (click)="uploadFile()"
            [disabled]="!selectedFile || uploading"
          >
            {{ uploading ? i18n.t.indexing : i18n.t.indexBtn }}
          </button>
        </div>

        <div class="alert alert-success" *ngIf="uploadMessage" style="margin: 0.5rem 0.9rem 0;">{{ uploadMessage }}</div>
        <div class="alert alert-error" *ngIf="uploadError" style="margin: 0.5rem 0.9rem 0;">{{ uploadError }}</div>

        <div class="doc-list">
          <h3>{{ i18n.t.indexedDocs }} ({{ documents.length }})</h3>
          <div *ngIf="documents.length === 0" class="muted">{{ i18n.t.noDocs }}</div>
          <div *ngFor="let doc of documents" class="doc-item">
            <div class="doc-name">{{ doc.filename }}</div>
            <div class="doc-meta">
              <span class="badge badge-mild">{{ doc.type }}</span>
              <span class="cat-pill" *ngIf="doc.category">{{ doc.category }}</span>
              <span>{{ doc.chunks }} {{ i18n.t.chunks }}</span>
            </div>
          </div>
        </div>
      </aside>
    </div>
  `,
  styles: [`
    .layout {
      display: grid;
      grid-template-columns: 230px 1fr 295px;
      gap: 1rem;
      min-height: calc(100vh - 110px);
    }
    .history-panel, .chat-panel, .kb-panel {
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }
    .panel-header {
      padding: 0.85rem 1rem;
      border-bottom: 1px solid var(--border);
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.5rem;
    }
    .panel-header h2 { margin: 0; font-size: 0.94rem; }
    .btn-sm { padding: 0.25rem 0.6rem; font-size: 0.9rem; }
    .session-label { font-size: 0.72rem; color: var(--text-muted); }
    .conv-list { padding: 0.65rem; overflow-y: auto; flex: 1; }
    .conv-item {
      padding: 0.55rem 0.65rem; border-radius: 8px; border: 1px solid transparent;
      cursor: pointer; margin-bottom: 0.4rem; background: var(--surface-alt);
    }
    .conv-item:hover { border-color: var(--chip-border); }
    .conv-item.active { border-color: var(--primary); background: var(--primary-soft); }
    .conv-title { font-size: 0.8rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .conv-bottom {
      margin-top: 0.2rem; display: flex; justify-content: space-between; align-items: center;
      font-size: 0.7rem; color: var(--text-muted);
    }
    .conv-del {
      border: none; background: transparent; color: var(--text-muted);
      font-size: 0.95rem; line-height: 1; padding: 0 0.2rem;
    }
    .conv-del:hover { color: var(--danger); }
    .messages {
      flex: 1; padding: 1.05rem; overflow-y: auto;
      display: flex; flex-direction: column; gap: 0.85rem;
      max-height: calc(100vh - 245px);
    }
    .empty-state { margin: auto; text-align: center; max-width: 540px; padding: 2rem 1rem; }
    .empty-state h3 { margin: 0 0 0.4rem; font-size: 1.1rem; }
    .empty-state p { margin: 0 0 1.2rem; color: var(--text-muted); font-size: 0.88rem; }
    .chips { display: flex; flex-wrap: wrap; gap: 0.5rem; justify-content: center; }
    .chip {
      background: var(--primary-soft); color: var(--primary);
      border: 1px solid var(--chip-border); border-radius: 999px;
      padding: 0.4rem 0.82rem; font-size: 0.8rem; font-weight: 500;
    }
    .chip:hover { background: var(--chip-hover); }
    .msg { display: flex; justify-content: flex-start; }
    .msg.user { justify-content: flex-end; }
    .bubble {
      max-width: 86%; background: var(--surface-alt); border: 1px solid var(--border);
      border-radius: 12px; padding: 0.7rem 0.95rem; font-size: 0.9rem;
    }
    .msg.user .bubble { background: var(--primary); color: #fff; border-color: var(--primary); }
    .msg.user .meta { color: rgba(255, 255, 255, 0.8); }
    .meta {
      display: flex; justify-content: space-between; gap: 1rem;
      font-size: 0.74rem; color: var(--text-muted); margin-bottom: 0.25rem;
    }
    .thinking { font-style: italic; color: var(--text-muted); }
    .meta-row {
      margin-top: 0.5rem; padding-top: 0.45rem; border-top: 1px dashed var(--border);
      display: flex; flex-wrap: wrap; gap: 0.35rem; align-items: center;
    }
    .row-label { font-size: 0.72rem; font-weight: 600; color: var(--text-muted); }
    .source-pill {
      font-size: 0.71rem; font-weight: 600; background: var(--primary-soft);
      color: var(--primary); padding: 0.14rem 0.45rem; border-radius: 6px;
    }
    .tool-pill {
      font-size: 0.7rem; font-weight: 600; background: #ede9fe;
      color: #5b21b6; padding: 0.14rem 0.45rem; border-radius: 6px;
    }
    .tool-pill.none { background: var(--code-bg); color: var(--text-muted); }
    :host-context([data-theme="dark"]) .tool-pill { background: rgba(139, 92, 246, 0.2); color: #c4b5fd; }
    .msg-actions {
      margin-top: 0.45rem; display: flex; gap: 0.4rem; flex-wrap: wrap;
    }
    .act-btn {
      font-size: 0.72rem; padding: 0.18rem 0.5rem; border-radius: 6px;
      border: 1px solid var(--border); background: var(--surface); color: var(--text-muted);
    }
    .act-btn:hover { border-color: var(--primary); color: var(--primary); }
    .composer {
      display: flex; gap: 0.6rem; padding: 0.85rem 1rem;
      border-top: 1px solid var(--border); background: var(--surface);
    }
    .composer input { flex: 1; }
    .upload-box { padding: 0.9rem 0.95rem; border-bottom: 1px solid var(--border); }
    .upload-label {
      display: flex; flex-direction: column; gap: 0.35rem;
      font-size: 0.8rem; font-weight: 500; color: var(--text-muted);
    }
    .upload-label input[type="file"] { font-size: 0.78rem; padding: 0.3rem; }
    .doc-list { padding: 0.9rem 0.95rem; overflow-y: auto; flex: 1; }
    .doc-list h3 {
      margin: 0 0 0.6rem; font-size: 0.78rem; color: var(--text-muted);
      text-transform: uppercase; letter-spacing: 0.04em;
    }
    .doc-item {
      padding: 0.55rem 0.65rem; border: 1px solid var(--border);
      border-radius: 8px; margin-bottom: 0.5rem; background: var(--surface-alt);
    }
    .doc-name { font-size: 0.79rem; font-weight: 600; word-break: break-all; }
    .doc-meta {
      margin-top: 0.25rem; display: flex; flex-wrap: wrap; align-items: center;
      gap: 0.4rem; font-size: 0.72rem; color: var(--text-muted);
    }
    .cat-pill {
      font-size: 0.68rem; font-weight: 600; padding: 0.1rem 0.4rem;
      border-radius: 999px; background: var(--primary-soft); color: var(--primary);
    }
    .muted { font-size: 0.8rem; color: var(--text-muted); }
    @media (max-width: 1120px) {
      .layout { grid-template-columns: 1fr 280px; }
      .history-panel { display: none; }
    }
    @media (max-width: 820px) {
      .layout { grid-template-columns: 1fr; }
    }
  `]
})
export class ChatTabComponent implements OnInit {
  @ViewChild('scrollBox') scrollBox?: ElementRef<HTMLDivElement>;

  messages: ChatMessage[] = [];
  conversations: ConversationSummary[] = [];
  draft = '';
  sending = false;
  error = '';
  conversationId?: string;
  copiedIndex: number | null = null;

  documents: IndexedDocument[] = [];
  selectedFile: File | null = null;
  uploadCategory: DocCategory = 'guideline';
  uploading = false;
  uploadMessage = '';
  uploadError = '';

  private readonly storageKey = 'vigilance-conversations';

  constructor(
    private readonly api: ApiService,
    private readonly sanitizer: DomSanitizer,
    private readonly cdr: ChangeDetectorRef,
    public readonly i18n: I18nService
  ) {}

  ngOnInit(): void {
    this.loadConversations();
    this.loadDocuments();
  }

  usePrompt(prompt: string): void {
    this.draft = prompt;
    this.send();
  }

  send(): void {
    const text = this.draft.trim();
    if (!text || this.sending) return;

    this.error = '';
    this.messages.push({
      role: 'user',
      content: text,
      sources: [],
      toolsUsed: [],
      timestamp: this.nowLabel()
    });
    this.draft = '';
    this.sending = true;
    this.scrollToBottom();

    this.api.sendChat(text, this.conversationId).subscribe({
      next: res => {
        this.conversationId = res.conversationId;
        this.upsertConversation(res.conversationId, text);
        this.messages.push({
          role: 'assistant',
          content: res.answer,
          sources: this.extractSources(res.answer),
          toolsUsed: res.toolsUsed ?? [],
          timestamp: this.nowLabel()
        });
        this.sending = false;
        this.cdr.detectChanges();
        this.scrollToBottom();
      },
      error: err => {
        this.error = err?.error?.message || 'Could not reach Agent service (http://localhost:8080).';
        this.sending = false;
        this.cdr.detectChanges();
      }
    });
  }

  newConversation(): void {
    this.conversationId = undefined;
    this.messages = [];
    this.error = '';
    this.cdr.detectChanges();
  }

  selectConversation(conv: ConversationSummary): void {
    this.conversationId = conv.id;
    this.error = '';
    this.api.getHistory(conv.id).subscribe({
      next: items => {
        this.messages = items
          .filter(m => m.role === 'user' || m.role === 'assistant')
          .map(m => ({
            role: m.role as 'user' | 'assistant',
            content: m.content,
            sources: m.role === 'assistant' ? this.extractSources(m.content) : [],
            toolsUsed: [],
            timestamp: ''
          }));
        this.cdr.detectChanges();
        this.scrollToBottom();
      },
      error: () => {
        this.messages = [];
        this.error = 'Conversation history not found in server memory.';
        this.cdr.detectChanges();
      }
    });
  }

  deleteConversation(conv: ConversationSummary, event: Event): void {
    event.stopPropagation();
    this.api.clearConversation(conv.id).subscribe({ error: () => {} });
    this.conversations = this.conversations.filter(c => c.id !== conv.id);
    this.saveConversations();
    if (this.conversationId === conv.id) {
      this.newConversation();
    }
    this.cdr.detectChanges();
  }

  copyMessage(content: string, index: number): void {
    navigator.clipboard?.writeText(content);
    this.copiedIndex = index;
    setTimeout(() => {
      if (this.copiedIndex === index) {
        this.copiedIndex = null;
        this.cdr.detectChanges();
      }
    }, 1500);
  }

  exportMarkdown(msg: ChatMessage): void {
    const header = `# VigilanceAI Safety Report\nGenerated: ${new Date().toISOString()}\n` +
      (msg.toolsUsed.length ? `Tools used: ${msg.toolsUsed.join(', ')}\n` : '') +
      (msg.sources.length ? `Sources: ${msg.sources.join(', ')}\n` : '') +
      `\n---\n\n`;
    const blob = new Blob([header + msg.content], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `vigilance-report-${Date.now()}.md`;
    a.click();
    URL.revokeObjectURL(url);
  }

  printReport(msg: ChatMessage): void {
    const win = window.open('', '_blank', 'width=820,height=700');
    if (!win) return;
    const sourcesHtml = msg.sources.length
      ? `<p><strong>Sources:</strong> ${msg.sources.join(', ')}</p>`
      : '';
    const toolsHtml = msg.toolsUsed.length
      ? `<p><strong>Tools invoked:</strong> ${msg.toolsUsed.join(', ')}</p>`
      : '';
    win.document.write(`
      <html><head><title>VigilanceAI Safety Report</title>
      <style>
        body { font-family: Inter, Arial, sans-serif; padding: 2rem; color: #13222b; line-height: 1.55; }
        h1 { color: #0f766e; border-bottom: 2px solid #0f766e; padding-bottom: 0.4rem; }
        pre { white-space: pre-wrap; font-family: inherit; }
        .meta { font-size: 0.85rem; color: #5b6d78; margin-bottom: 1rem; }
      </style></head>
      <body>
        <h1>VigilanceAI — Pharmacovigilance Report</h1>
        <div class="meta">${new Date().toLocaleString()} ${toolsHtml} ${sourcesHtml}</div>
        <pre>${msg.content.replace(/</g, '&lt;')}</pre>
      </body></html>
    `);
    win.document.close();
    win.print();
  }

  loadDocuments(): void {
    this.api.getDocuments().subscribe({
      next: docs => {
        this.documents = docs;
        this.cdr.detectChanges();
      },
      error: () => {
        this.documents = [];
        this.cdr.detectChanges();
      }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files && input.files.length > 0 ? input.files[0] : null;
    this.uploadMessage = '';
    this.uploadError = '';
  }

  uploadFile(): void {
    if (!this.selectedFile || this.uploading) return;
    this.uploading = true;
    this.uploadMessage = '';
    this.uploadError = '';

    this.api.uploadDocument(this.selectedFile, this.uploadCategory).subscribe({
      next: res => {
        this.uploadMessage = `Indexed "${res.filename}" [${res.category}] (${res.chunksAdded} chunks).`;
        this.selectedFile = null;
        this.uploading = false;
        this.cdr.detectChanges();
        this.loadDocuments();
      },
      error: err => {
        this.uploadError = err?.error?.error || 'Upload failed. Check that MS3 (9091) and Ollama are running.';
        this.uploading = false;
        this.cdr.detectChanges();
      }
    });
  }

  renderMarkdown(raw: string): SafeHtml {
    const escaped = raw
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');
    const lines = escaped.split('\n');
    const html: string[] = [];
    let inList = false;

    for (const line of lines) {
      const trimmed = line.trim();
      if (trimmed.startsWith('### ') || trimmed.startsWith('## ')) {
        if (inList) { html.push('</ul>'); inList = false; }
        html.push(`<h3>${this.inlineFormat(trimmed.replace(/^#{2,3}\s+/, ''))}</h3>`);
      } else if (/^[-*]\s+/.test(trimmed) || /^\d+\.\s+/.test(trimmed)) {
        if (!inList) { html.push('<ul>'); inList = true; }
        html.push(`<li>${this.inlineFormat(trimmed.replace(/^[-*]\s+/, '').replace(/^\d+\.\s+/, ''))}</li>`);
      } else if (trimmed === '') {
        if (inList) { html.push('</ul>'); inList = false; }
      } else {
        if (inList) { html.push('</ul>'); inList = false; }
        html.push(`<p>${this.inlineFormat(trimmed)}</p>`);
      }
    }
    if (inList) html.push('</ul>');
    return this.sanitizer.bypassSecurityTrustHtml(html.join(''));
  }

  private inlineFormat(text: string): string {
    return text
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/`([^`]+)`/g, '<code>$1</code>');
  }

  private extractSources(answer: string): string[] {
    const matches = answer.match(/\b(VIG-\d{4}-\d{4}|DOC-PV-\d{3}|[\w-]+\.(?:txt|pdf))\b/gi) || [];
    return Array.from(new Set(matches));
  }

  private upsertConversation(id: string, firstMessage: string): void {
    const existing = this.conversations.find(c => c.id === id);
    const label = this.nowLabel();
    if (existing) {
      existing.updatedAt = label;
    } else {
      const title = firstMessage.length > 36 ? firstMessage.slice(0, 36) + '...' : firstMessage;
      this.conversations.unshift({ id, title, updatedAt: label });
    }
    this.saveConversations();
  }

  private loadConversations(): void {
    try {
      const raw = localStorage.getItem(this.storageKey);
      this.conversations = raw ? JSON.parse(raw) : [];
    } catch {
      this.conversations = [];
    }
  }

  private saveConversations(): void {
    localStorage.setItem(this.storageKey, JSON.stringify(this.conversations.slice(0, 20)));
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      const el = this.scrollBox?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    }, 30);
  }

  private nowLabel(): string {
    return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }
}
