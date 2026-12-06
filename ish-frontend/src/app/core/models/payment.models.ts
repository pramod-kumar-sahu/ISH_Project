export type ProgramType = 'MEDICAID' | 'SNAP' | 'TANF';
export type PaymentChannel = 'EBT_CARD' | 'DIRECT_DEPOSIT' | 'CHECK';
export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED';
export type LedgerEntryType = 'CREDIT_ISSUED' | 'DEBIT_DISBURSED' | 'ADJUSTMENT_CREDIT' | 'RECOUPMENT_DEBIT';

export interface BenefitAccountResponse {
  accountUuid: string;
  caseNumber: string;
  citizenUsername: string;
  programType: ProgramType;
  ebtCardLast4: string;
  paymentChannel: PaymentChannel;
  monthlyAuthorized: number;
  currentBalance: number;
  accountStatus: AccountStatus;
  updatedAt: string;
}

export interface PaymentTransactionResponse {
  transactionUuid: string;
  idempotencyKey: string;
  caseNumber: string;
  citizenUsername: string;
  programType: ProgramType;
  entryType: LedgerEntryType;
  amount: number;
  balanceAfter: number;
  paymentChannel: PaymentChannel;
  billingPeriod: string;
  status: string;
  referenceCode?: string;
  authorizedBy: string;
  idempotentReplay: boolean;
  createdAt: string;
}

export interface PayoutBatchResponse {
  batchUuid: string;
  batchNumber: string;
  programType: ProgramType;
  billingPeriod: string;
  totalCasesProcessed: number;
  totalAmountDisbursed: number;
  executedBy: string;
  status: string;
  createdAt: string;
}

export interface CitizenLedgerSummaryResponse {
  citizenUsername: string;
  totalAvailableBalance: number;
  accounts: BenefitAccountResponse[];
  recentTransactions: PaymentTransactionResponse[];
}

export interface OverpaymentClaimResponse {
  claimUuid: string;
  caseNumber: string;
  citizenUsername: string;
  overpaymentReason: string;
  originalOverpaidAmount: number;
  remainingBalance: number;
  monthlyRecoupmentCap: number;
  claimStatus: string;
  createdBy: string;
  createdAt: string;
}
