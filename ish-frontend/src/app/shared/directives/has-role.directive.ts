import { Directive, Input, TemplateRef, ViewContainerRef, effect, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Directive({
  selector: '[appHasRole]',
  standalone: true
})
export class HasRoleDirective {
  private readonly templateRef = inject(TemplateRef<unknown>);
  private readonly viewContainer = inject(ViewContainerRef);
  private readonly authService = inject(AuthService);

  private requiredRoles: string[] = [];
  private hasView = false;

  constructor() {
    effect(() => {
      this.authService.roles();
      this.updateView();
    });
  }

  @Input()
  set appHasRole(roles: string[]) {
    this.requiredRoles = roles ?? [];
    this.updateView();
  }

  private updateView(): void {
    const allowed = this.authService.hasAnyRole(this.requiredRoles);
    if (allowed && !this.hasView) {
      this.viewContainer.createEmbeddedView(this.templateRef);
      this.hasView = true;
    } else if (!allowed && this.hasView) {
      this.viewContainer.clear();
      this.hasView = false;
    }
  }
}
