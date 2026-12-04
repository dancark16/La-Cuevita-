import { Component, computed, inject, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { NotificationService } from '../../services/notification.service';
import { httpErrorMessage } from '../../util/http-error';
import { generatePassword, isPasswordValid, passwordChecks } from '../../util/password-policy';
import { ModalComponent } from '../modal/modal.component';

/** Ventana para que cada persona cambie su propia contraseña (panel y tienda). */
@Component({
  selector: 'app-change-password-modal',
  standalone: true,
  imports: [ReactiveFormsModule, ModalComponent],
  templateUrl: './change-password-modal.component.html',
  styleUrl: './change-password-modal.component.scss',
})
export class ChangePasswordModalComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotificationService);

  readonly closed = output<void>();

  readonly saving = signal(false);
  readonly showPasswords = signal(false);

  /** Las cuentas del panel tienen reglas más estrictas que las clientas. */
  readonly panel = this.auth.isAdmin;

  readonly form = this.fb.nonNullable.group({
    current: ['', Validators.required],
    next: ['', Validators.required],
    confirm: ['', Validators.required],
  });

  private readonly values = toSignal(this.form.valueChanges, { initialValue: this.form.getRawValue() });

  readonly checks = computed(() => passwordChecks(this.values().next ?? '', this.auth.user()?.email ?? '', this.panel()));
  readonly mismatch = computed(() => !!this.values().confirm && this.values().confirm !== this.values().next);
  readonly canSubmit = computed(() => {
    const v = this.values();
    return (
      !!v.current &&
      isPasswordValid(v.next ?? '', this.auth.user()?.email ?? '', this.panel()) &&
      v.next === v.confirm &&
      v.next !== v.current
    );
  });

  /** Propone una contraseña segura: queda escrita en los dos campos y visible para poder guardarla. */
  generate(): void {
    const password = generatePassword();
    this.form.patchValue({ next: password, confirm: password });
    this.showPasswords.set(true);
  }

  save(): void {
    if (!this.canSubmit()) {
      this.form.markAllAsTouched();
      return;
    }
    const { current, next } = this.form.getRawValue();
    this.saving.set(true);
    this.auth.changePassword(current, next).subscribe({
      next: () => {
        this.notify.success('Contraseña cambiada. Se cerraron tus otras sesiones.');
        this.closed.emit();
      },
      error: (error) => {
        this.saving.set(false);
        this.notify.error(httpErrorMessage(error));
      },
    });
  }
}
