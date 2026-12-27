import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import {
  AdverseEventReport,
  AdverseEventReportRequest,
  Drug,
  Outcome,
  Severity
} from '../../models/vigilance.models';

@Component({
  selector: 'app-management-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <!-- KPI Summary Cards -->
    <div class="kpi-row">
      <div class="card kpi-card">
        <span class="kpi-label">{{ i18n.t.kpiDrugs }}</span>
        <strong class="kpi-value">{{ drugs.length }}</strong>
      </div>
      <div class="card kpi-card">
        <span class="kpi-label">{{ i18n.t.kpiReports }}</span>
        <strong class="kpi-value">{{ allReportsCount }}</strong>
      </div>
      <div class="card kpi-card danger">
        <span class="kpi-label">{{ i18n.t.kpiSevere }}</span>
        <strong class="kpi-value">{{ severeCount }}</strong>
      </div>
    </div>

    <div class="subnav">
      <button class="btn" [class.btn-primary]="section === 'reports'" [class.btn-ghost]="section !== 'reports'"
              (click)="section = 'reports'">
        {{ i18n.t.reportsBtn }} ({{ filteredReports.length }})
      </button>
      <button class="btn" [class.btn-primary]="section === 'drugs'" [class.btn-ghost]="section !== 'drugs'"
              (click)="section = 'drugs'">
        {{ i18n.t.drugsBtn }} ({{ filteredDrugs.length }})
      </button>
    </div>

    <div class="alert alert-success" *ngIf="success">{{ success }}</div>
    <div class="alert alert-error" *ngIf="error">{{ error }}</div>

    <!-- ADR REPORTS SECTION -->
    <div *ngIf="section === 'reports'" class="stack">
      <section class="card pad">
        <h2>{{ editingReportId ? i18n.t.editReportTitle : i18n.t.addReportTitle }}</h2>
        <form class="form-grid" (ngSubmit)="saveReport()">
          <input [(ngModel)]="reportForm.caseReference" name="caseReference" [placeholder]="i18n.t.caseRef" required />
          <select [(ngModel)]="reportForm.drugId" name="drugId" required>
            <option [ngValue]="0" disabled>{{ i18n.t.selectDrug }}</option>
            <option *ngFor="let d of drugs" [ngValue]="d.id">{{ d.name }}</option>
          </select>
          <input [(ngModel)]="reportForm.reaction" name="reaction" [placeholder]="i18n.t.reaction" required />
          <select [(ngModel)]="reportForm.severity" name="severity">
            <option *ngFor="let s of severities" [value]="s">{{ s }}</option>
          </select>
          <select [(ngModel)]="reportForm.outcome" name="outcome">
            <option *ngFor="let o of outcomes" [value]="o">{{ o }}</option>
          </select>
          <input type="number" [(ngModel)]="reportForm.patientAge" name="patientAge" [placeholder]="i18n.t.age" />
          <select [(ngModel)]="reportForm.patientSex" name="patientSex">
            <option value="F">F</option>
            <option value="M">M</option>
            <option value="OTHER">OTHER</option>
          </select>
          <input [(ngModel)]="reportForm.reporterRole" name="reporterRole" [placeholder]="i18n.t.reporter" />
          <input class="span-2" [(ngModel)]="reportForm.description" name="description" [placeholder]="i18n.t.description" />
          <div class="form-actions">
            <button type="submit" class="btn btn-primary">
              {{ editingReportId ? i18n.t.updateReportBtn : i18n.t.addReportBtn }}
            </button>
            <button *ngIf="editingReportId" type="button" class="btn btn-ghost" (click)="cancelReportEdit()">
              {{ i18n.t.cancelBtn }}
            </button>
          </div>
        </form>
      </section>

      <section class="card pad">
        <div class="table-header">
          <h2>{{ i18n.t.registeredReports }}</h2>
          <div class="filters">
            <input [(ngModel)]="reportSearch" name="reportSearch" [placeholder]="i18n.t.searchReports" />
            <select [(ngModel)]="severityFilter" (change)="loadReports()">
              <option value="ALL">{{ i18n.t.allSeverities }}</option>
              <option *ngFor="let s of severities" [value]="s">{{ s }}</option>
            </select>
          </div>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>{{ i18n.t.colRef }}</th>
                <th>{{ i18n.t.colDrug }}</th>
                <th>{{ i18n.t.colReaction }}</th>
                <th>{{ i18n.t.colSeverity }}</th>
                <th>{{ i18n.t.colOutcome }}</th>
                <th>{{ i18n.t.colDate }}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let r of filteredReports">
                <td><strong>{{ r.caseReference }}</strong></td>
                <td>{{ r.drug.name }}</td>
                <td>
                  <div>{{ r.reaction }}</div>
                  <div class="desc">{{ r.description }}</div>
                </td>
                <td><span class="badge" [ngClass]="'badge-' + r.severity.toLowerCase()">{{ r.severity }}</span></td>
                <td>{{ r.outcome }}</td>
                <td>{{ r.reportDate }}</td>
                <td class="row-actions">
                  <button class="btn btn-ghost btn-xs" (click)="startReportEdit(r)">{{ i18n.t.editBtn }}</button>
                  <button class="btn btn-danger" (click)="removeReport(r.id)">{{ i18n.t.deleteBtn }}</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <!-- DRUGS SECTION -->
    <div *ngIf="section === 'drugs'" class="stack">
      <section class="card pad">
        <h2>{{ editingDrugId ? i18n.t.editDrugTitle : i18n.t.addDrugTitle }}</h2>
        <form class="form-grid" (ngSubmit)="saveDrug()">
          <input [(ngModel)]="drugForm.name" name="name" [placeholder]="i18n.t.drugName" required />
          <input [(ngModel)]="drugForm.activeIngredient" name="activeIngredient" [placeholder]="i18n.t.activeIngredient" required />
          <input [(ngModel)]="drugForm.therapeuticClass" name="therapeuticClass" [placeholder]="i18n.t.therapeuticClass" />
          <input [(ngModel)]="drugForm.manufacturer" name="manufacturer" [placeholder]="i18n.t.manufacturer" />
          <div class="form-actions">
            <button type="submit" class="btn btn-primary">
              {{ editingDrugId ? i18n.t.updateDrugBtn : i18n.t.addDrugBtn }}
            </button>
            <button *ngIf="editingDrugId" type="button" class="btn btn-ghost" (click)="cancelDrugEdit()">
              {{ i18n.t.cancelBtn }}
            </button>
          </div>
        </form>
      </section>

      <section class="card pad">
        <div class="table-header">
          <h2>{{ i18n.t.registeredDrugs }}</h2>
          <input [(ngModel)]="drugSearch" name="drugSearch" [placeholder]="i18n.t.searchDrugs" />
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>{{ i18n.t.drugName }}</th>
                <th>{{ i18n.t.activeIngredient }}</th>
                <th>{{ i18n.t.therapeuticClass }}</th>
                <th>{{ i18n.t.manufacturer }}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let d of filteredDrugs">
                <td><strong>{{ d.name }}</strong></td>
                <td>{{ d.activeIngredient }}</td>
                <td>{{ d.therapeuticClass }}</td>
                <td>{{ d.manufacturer }}</td>
                <td class="row-actions">
                  <button class="btn btn-ghost btn-xs" (click)="startDrugEdit(d)">{{ i18n.t.editBtn }}</button>
                  <button class="btn btn-danger" (click)="d.id && removeDrug(d.id)">{{ i18n.t.deleteBtn }}</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>
  `,
  styles: [`
    .kpi-row {
      display: grid; grid-template-columns: repeat(3, 1fr);
      gap: 0.9rem; margin-bottom: 1rem;
    }
    .kpi-card {
      padding: 0.9rem 1.15rem; display: flex; flex-direction: column; gap: 0.2rem;
    }
    .kpi-label { font-size: 0.78rem; font-weight: 600; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.04em; }
    .kpi-value { font-size: 1.65rem; font-weight: 700; color: var(--primary); }
    .kpi-card.danger .kpi-value { color: var(--danger); }
    .subnav { display: flex; gap: 0.6rem; margin-bottom: 1rem; }
    .stack { display: flex; flex-direction: column; gap: 1.1rem; }
    .pad { padding: 1.1rem 1.25rem; }
    h2 { margin: 0 0 0.85rem; font-size: 1rem; }
    .form-grid {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
      gap: 0.65rem; align-items: center;
    }
    .form-actions { display: flex; gap: 0.45rem; }
    .span-2 { grid-column: span 2; }
    .table-header {
      display: flex; align-items: center; justify-content: space-between;
      gap: 0.75rem; flex-wrap: wrap; margin-bottom: 0.6rem;
    }
    .table-header h2 { margin: 0; }
    .filters { display: flex; gap: 0.5rem; flex-wrap: wrap; }
    .table-wrap { overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; font-size: 0.88rem; }
    th, td {
      text-align: left; padding: 0.6rem 0.65rem;
      border-bottom: 1px solid var(--border); vertical-align: top;
    }
    th {
      font-size: 0.76rem; text-transform: uppercase;
      letter-spacing: 0.04em; color: var(--text-muted);
    }
    .row-actions { display: flex; gap: 0.35rem; white-space: nowrap; }
    .btn-xs { padding: 0.35rem 0.65rem; font-size: 0.82rem; }
    .desc { font-size: 0.78rem; color: var(--text-muted); max-width: 340px; }
    @media (max-width: 720px) {
      .kpi-row { grid-template-columns: 1fr; }
      .span-2 { grid-column: span 1; }
    }
  `]
})
export class ManagementTabComponent implements OnInit {
  section: 'reports' | 'drugs' = 'reports';
  drugs: Drug[] = [];
  reports: AdverseEventReport[] = [];
  allReportsCount = 0;
  severeCount = 0;

  severityFilter: Severity | 'ALL' = 'ALL';
  reportSearch = '';
  drugSearch = '';

  readonly severities: Severity[] = ['MILD', 'MODERATE', 'SEVERE', 'LIFE_THREATENING'];
  readonly outcomes: Outcome[] = ['RECOVERED', 'RECOVERING', 'NOT_RECOVERED', 'FATAL', 'UNKNOWN'];

  drugForm: Drug = this.emptyDrug();
  reportForm: AdverseEventReportRequest = this.emptyReport();
  editingDrugId: number | null = null;
  editingReportId: number | null = null;

  success = '';
  error = '';

  constructor(
    private readonly api: ApiService,
    private readonly cdr: ChangeDetectorRef,
    public readonly i18n: I18nService
  ) {}

  ngOnInit(): void {
    this.loadDrugs();
    this.loadReports();
  }

  get filteredReports(): AdverseEventReport[] {
    const q = this.reportSearch.trim().toLowerCase();
    if (!q) return this.reports;
    return this.reports.filter(r =>
      r.caseReference.toLowerCase().includes(q) ||
      r.drug.name.toLowerCase().includes(q) ||
      r.reaction.toLowerCase().includes(q) ||
      (r.description || '').toLowerCase().includes(q)
    );
  }

  get filteredDrugs(): Drug[] {
    const q = this.drugSearch.trim().toLowerCase();
    if (!q) return this.drugs;
    return this.drugs.filter(d =>
      d.name.toLowerCase().includes(q) ||
      d.activeIngredient.toLowerCase().includes(q) ||
      (d.therapeuticClass || '').toLowerCase().includes(q)
    );
  }

  loadDrugs(): void {
    this.api.getDrugs().subscribe({
      next: drugs => {
        this.drugs = drugs;
        if (!this.reportForm.drugId && drugs.length > 0 && drugs[0].id) {
          this.reportForm.drugId = drugs[0].id;
        }
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Could not load drugs from MS2 (http://localhost:9090).';
        this.cdr.detectChanges();
      }
    });
  }

  loadReports(): void {
    this.api.getReports(this.severityFilter).subscribe({
      next: reports => {
        this.reports = reports;
        if (this.severityFilter === 'ALL') {
          this.allReportsCount = reports.length;
          this.severeCount = reports.filter(r => r.severity === 'SEVERE' || r.severity === 'LIFE_THREATENING').length;
        }
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Could not load ADR reports from MS2 (http://localhost:9090).';
        this.cdr.detectChanges();
      }
    });
  }

  startDrugEdit(d: Drug): void {
    this.editingDrugId = d.id ?? null;
    this.drugForm = { ...d };
    this.clearAlerts();
  }

  cancelDrugEdit(): void {
    this.editingDrugId = null;
    this.drugForm = this.emptyDrug();
  }

  saveDrug(): void {
    this.clearAlerts();
    const obs = this.editingDrugId
      ? this.api.updateDrug(this.editingDrugId, this.drugForm)
      : this.api.createDrug(this.drugForm);
    const label = this.editingDrugId ? 'updated' : 'added';

    obs.subscribe({
      next: () => {
        this.success = `Drug "${this.drugForm.name}" ${label}.`;
        this.cancelDrugEdit();
        this.cdr.detectChanges();
        this.loadDrugs();
      },
      error: err => {
        this.error = this.formatError(err, `Failed to save drug.`);
        this.cdr.detectChanges();
      }
    });
  }

  removeDrug(id: number): void {
    this.clearAlerts();
    this.api.deleteDrug(id).subscribe({
      next: () => {
        this.success = 'Drug deleted.';
        if (this.editingDrugId === id) this.cancelDrugEdit();
        this.cdr.detectChanges();
        this.loadDrugs();
        this.loadReports();
      },
      error: () => {
        this.error = 'Failed to delete drug.';
        this.cdr.detectChanges();
      }
    });
  }

  startReportEdit(r: AdverseEventReport): void {
    this.editingReportId = r.id;
    this.reportForm = {
      caseReference: r.caseReference,
      reaction: r.reaction,
      description: r.description || '',
      severity: r.severity,
      outcome: r.outcome || 'UNKNOWN',
      patientAge: r.patientAge,
      patientSex: r.patientSex || 'F',
      reportDate: r.reportDate || new Date().toISOString().slice(0, 10),
      reporterRole: r.reporterRole || '',
      drugId: r.drug.id || 0
    };
    this.clearAlerts();
  }

  cancelReportEdit(): void {
    this.editingReportId = null;
    const defaultDrugId = this.drugs[0]?.id || 0;
    this.reportForm = this.emptyReport();
    this.reportForm.drugId = defaultDrugId;
  }

  saveReport(): void {
    this.clearAlerts();
    if (!this.reportForm.drugId) {
      this.error = 'Please select a drug.';
      this.cdr.detectChanges();
      return;
    }
    const obs = this.editingReportId
      ? this.api.updateReport(this.editingReportId, this.reportForm)
      : this.api.createReport(this.reportForm);
    const label = this.editingReportId ? 'updated' : 'added';

    obs.subscribe({
      next: () => {
        this.success = `Report "${this.reportForm.caseReference}" ${label}.`;
        this.cancelReportEdit();
        this.cdr.detectChanges();
        this.loadReports();
      },
      error: err => {
        this.error = this.formatError(err, 'Failed to save report.');
        this.cdr.detectChanges();
      }
    });
  }

  removeReport(id: number): void {
    this.clearAlerts();
    this.api.deleteReport(id).subscribe({
      next: () => {
        this.success = 'Report deleted.';
        if (this.editingReportId === id) this.cancelReportEdit();
        this.cdr.detectChanges();
        this.loadReports();
      },
      error: () => {
        this.error = 'Failed to delete report.';
        this.cdr.detectChanges();
      }
    });
  }

  private formatError(err: any, fallback: string): string {
    const details = err?.error?.details;
    if (details && typeof details === 'object') {
      return Object.entries(details).map(([k, v]) => `${k}: ${v}`).join(' | ');
    }
    return err?.error?.message || fallback;
  }

  private clearAlerts(): void {
    this.success = '';
    this.error = '';
  }

  private emptyDrug(): Drug {
    return { name: '', activeIngredient: '', therapeuticClass: '', manufacturer: '' };
  }

  private emptyReport(): AdverseEventReportRequest {
    return {
      caseReference: '',
      reaction: '',
      description: '',
      severity: 'MODERATE',
      outcome: 'RECOVERED',
      patientAge: 45,
      patientSex: 'F',
      reportDate: new Date().toISOString().slice(0, 10),
      reporterRole: 'Physician',
      drugId: 0
    };
  }
}
