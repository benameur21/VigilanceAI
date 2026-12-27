import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import { ChatTabComponent } from './components/chat-tab/chat-tab.component';
import { ManagementTabComponent } from './components/management-tab/management-tab.component';
import { I18nService } from './services/i18n.service';
import { ApiService } from './services/api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, ChatTabComponent, ManagementTabComponent],
  template: `
    <div class="shell">
      <header class="topbar">
        <div class="brand">
          <div class="logo" aria-hidden="true">
            <svg viewBox="0 0 36 36" width="24" height="24" fill="none">
              <path
                d="M18 4.5l10 4.2v8.1c0 6.6-4.3 12.5-10 14.7-5.7-2.2-10-8.1-10-14.7V8.7L18 4.5z"
                stroke="currentColor"
                stroke-width="2.2"
                stroke-linejoin="round"
              />
              <path
                d="M11.5 18h3.1l1.9-4 3 8 2-4h3"
                stroke="currentColor"
                stroke-width="2.2"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </div>
          <div>
            <h1>VigilanceAI</h1>
            <p class="subtitle">{{ i18n.t.subtitle }}</p>
          </div>
        </div>

        <nav class="tabs" role="tablist">
          <button role="tab" [class.active]="activeTab === 'chat'" (click)="activeTab = 'chat'">
            {{ i18n.t.tabChat }}
          </button>
          <button role="tab" [class.active]="activeTab === 'management'" (click)="activeTab = 'management'">
            {{ i18n.t.tabManagement }}
          </button>
        </nav>

        <div class="actions">
          <div class="services" (click)="checkHealth()" title="Click to refresh service status">
            <span class="dot" [class.up]="health.agent" [class.down]="!health.agent" title="MS1 Agent Client (8080)">
              <i class="led"></i>8080
            </span>
            <span class="dot" [class.up]="health.data" [class.down]="!health.data" title="MS2 Data MCP & REST (9090)">
              <i class="led"></i>9090
            </span>
            <span class="dot" [class.up]="health.rag" [class.down]="!health.rag" title="MS3 RAG MCP (9091)">
              <i class="led"></i>9091
            </span>
          </div>

          <button
            class="icon-btn lang-btn"
            (click)="i18n.toggle()"
            [title]="i18n.lang() === 'en' ? 'Switch to French' : 'Passer en anglais'"
          >
            {{ i18n.lang() === 'en' ? 'FR' : 'EN' }}
          </button>

          <button
            class="icon-btn"
            (click)="toggleTheme()"
            [title]="darkMode ? 'Light mode' : 'Dark mode'"
            [attr.aria-label]="darkMode ? 'Light mode' : 'Dark mode'"
          >
            <svg *ngIf="!darkMode" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>
            </svg>
            <svg *ngIf="darkMode" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="5"/>
              <line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/>
              <line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/>
              <line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/>
              <line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/>
            </svg>
          </button>
        </div>
      </header>

      <main class="main">
        <app-chat-tab *ngIf="activeTab === 'chat'" />
        <app-management-tab *ngIf="activeTab === 'management'" />
      </main>
    </div>
  `,
  styles: [`
    .shell { min-height: 100vh; display: flex; flex-direction: column; }
    .topbar {
      background: var(--surface);
      border-bottom: 1px solid var(--border);
      padding: 0.7rem 1.5rem;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      position: sticky;
      top: 0;
      z-index: 20;
    }
    .brand { display: flex; align-items: center; gap: 0.7rem; }
    .logo {
      width: 38px; height: 38px; border-radius: 11px;
      background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%);
      color: #fff; display: grid; place-items: center;
      box-shadow: 0 2px 8px rgba(15, 118, 110, 0.3);
    }
    h1 { margin: 0; font-size: 1.05rem; font-weight: 700; letter-spacing: -0.01em; }
    .subtitle { margin: 0; font-size: 0.74rem; color: var(--text-muted); }
    .tabs {
      display: flex; gap: 0.35rem; background: var(--bg);
      padding: 0.25rem; border-radius: 10px; border: 1px solid var(--border);
    }
    .tabs button {
      border: none; background: transparent; padding: 0.45rem 1.1rem;
      border-radius: 8px; font-size: 0.9rem; font-weight: 500; color: var(--text-muted);
    }
    .tabs button.active {
      background: var(--surface); color: var(--primary);
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.12);
    }
    .actions { display: flex; align-items: center; gap: 0.5rem; }
    .services { display: flex; gap: 0.35rem; margin-right: 0.25rem; cursor: pointer; }
    .dot {
      display: inline-flex; align-items: center; gap: 0.3rem;
      font-size: 0.72rem; font-weight: 600; padding: 0.22rem 0.52rem;
      border-radius: 999px; background: var(--surface-alt); border: 1px solid var(--border);
      color: var(--text-muted);
    }
    .led { width: 7px; height: 7px; border-radius: 50%; background: #9ca3af; }
    .dot.up { color: #15803d; border-color: #bbf7d0; background: #dcfce7; }
    .dot.up .led { background: #16a34a; }
    .dot.down { color: var(--danger); border-color: #fecaca; background: var(--danger-soft); }
    .dot.down .led { background: #dc2626; }
    :host-context([data-theme="dark"]) .dot.up { background: rgba(34, 197, 94, 0.15); border-color: rgba(34, 197, 94, 0.35); color: #4ade80; }
    .icon-btn {
      width: 34px; height: 34px; border-radius: 8px;
      border: 1px solid var(--border); background: var(--surface-alt); color: var(--text);
      display: grid; place-items: center; font-size: 0.78rem; font-weight: 700;
    }
    .icon-btn:hover { border-color: var(--primary); color: var(--primary); }
    .lang-btn { width: auto; padding: 0 0.65rem; }
    .main {
      flex: 1; padding: 1.15rem 1.25rem;
      max-width: 1460px; width: 100%; margin: 0 auto;
    }
    @media (max-width: 860px) {
      .services { display: none; }
      .topbar { padding: 0.65rem 1rem; }
      .main { padding: 0.85rem; }
    }
  `]
})
export class AppComponent implements OnInit, OnDestroy {
  activeTab: 'chat' | 'management' = 'chat';
  darkMode = false;
  health = { agent: false, data: false, rag: false };
  private timer?: ReturnType<typeof setInterval>;

  constructor(
    public readonly i18n: I18nService,
    private readonly api: ApiService,
    private readonly cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.darkMode = localStorage.getItem('vigilance-theme') === 'dark';
    this.applyTheme();
    this.checkHealth();
    this.timer = setInterval(() => this.checkHealth(), 30000);
  }

  ngOnDestroy(): void {
    if (this.timer) clearInterval(this.timer);
  }

  checkHealth(): void {
    forkJoin({
      agent: this.api.checkAgentHealth(),
      data: this.api.checkDataHealth(),
      rag: this.api.checkRagHealth()
    }).subscribe(res => {
      this.health = res;
      this.cdr.detectChanges();
    });
  }

  toggleTheme(): void {
    this.darkMode = !this.darkMode;
    localStorage.setItem('vigilance-theme', this.darkMode ? 'dark' : 'light');
    this.applyTheme();
  }

  private applyTheme(): void {
    document.documentElement.setAttribute('data-theme', this.darkMode ? 'dark' : 'light');
  }
}
