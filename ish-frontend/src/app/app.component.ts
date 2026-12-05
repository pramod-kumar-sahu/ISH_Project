import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet],
  templateUrl: './app.component.html'
})
export class AppComponent {
  title = signal('Integrated Social Health (ISH) Benefits Management');
  systemStatus = signal('Sprint 0 Foundation Operational');
  currentYear = new Date().getFullYear();
}
