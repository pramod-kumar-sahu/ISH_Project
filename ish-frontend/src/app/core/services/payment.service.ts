import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_CONFIG } from '../config/api.config';
import {
  BenefitAccountResponse,
  CitizenLedgerSummaryResponse,
  LedgerEntryType,
  PaymentChannel,
  PaymentTransactionResponse,
  PayoutBatchResponse,
  ProgramType
} from '../models/payment.models';

@Injectable({
  providedIn: 'root'
})
export class PaymentService {
  private readonly http = inject(HttpClient);

  getMyLedger(): Observable<CitizenLedgerSummaryResponse> {
    return this.http.get<CitizenLedgerSummaryResponse>(`${API_CONFIG.baseUrl}/payments/my-ledger`);
  }

  listAllAccounts(): Observable<BenefitAccountResponse[]> {
    return this.http.get<BenefitAccountResponse[]>(`${API_CONFIG.baseUrl}/payments/accounts`);
  }

  provisionAccount(payload: {
    caseNumber: string;
    citizenUsername: string;
    programType: ProgramType;
    paymentChannel: PaymentChannel;
    monthlyAuthorized: number;
  }): Observable<BenefitAccountResponse> {
    return this.http.post<BenefitAccountResponse>(`${API_CONFIG.baseUrl}/payments/accounts`, payload);
  }

  postTransaction(payload: {
    caseNumber: string;
    idempotencyKey: string;
    entryType: LedgerEntryType;
    amount: number;
    billingPeriod: string;
    referenceCode?: string;
  }): Observable<PaymentTransactionResponse> {
    return this.http.post<PaymentTransactionResponse>(`${API_CONFIG.baseUrl}/payments/issue`, payload);
  }

  runBatch(programType: ProgramType, billingPeriod: string): Observable<PayoutBatchResponse> {
    return this.http.post<PayoutBatchResponse>(`${API_CONFIG.baseUrl}/payments/batches/run`, {
      programType,
      billingPeriod
    });
  }

  getBatches(): Observable<PayoutBatchResponse[]> {
    return this.http.get<PayoutBatchResponse[]>(`${API_CONFIG.baseUrl}/payments/batches`);
  }
}
