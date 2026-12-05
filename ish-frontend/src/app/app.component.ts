import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';
import { LoadingService } from './core/services/loading.service';
import { HasRoleDirective } from './shared/directives/has-role.directive';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, HasRoleDirective],
  templateUrl: './app.component.html'
})
export class AppComponent {
  readonly authService = inject(AuthService);
  readonly loadingService = inject(LoadingService);

  title = signal('Integrated Social Health (ISH) Benefits Management');
  currentYear = new Date().getFullYear();

  logout(): void {
    this.authService.logout(true);
  }
}
