import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should require username and password before submitting', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    component.onSubmit();
    expect(component.loginForm.invalid).toBeTrue();
  });

  it('should display RFC 7807 lockout message on 423 error', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    component.loginForm.setValue({ usernameOrEmail: 'mark', password: 'wrong' });
    component.onSubmit();

    const req = httpMock.expectOne('/api/v1/auth/login');
    req.flush(
      { detail: 'Account locked for 30 minutes due to excessive failed attempts' },
      { status: 423, statusText: 'Locked' }
    );

    fixture.detectChanges();
    expect(component.errorMessage()).toContain('Account locked for 30 minutes');
  });
});
