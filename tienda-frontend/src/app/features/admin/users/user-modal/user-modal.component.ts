import { Component, computed, inject, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ModalComponent } from '../../../../shared/components/modal/modal.component';
import { SelectComponent, SelectOption } from '../../../../shared/components/select/select.component';
import { NotificationService } from '../../../../shared/services/notification.service';
import { httpErrorMessage } from '../../../../shared/util/http-error';
import { generatePassword, isPasswordValid, passwordChecks } from '../../../../shared/util/password-policy';
import { AdminUsersService, UserRoleName } from '../admin-users.service';

/** Una cuenta del panel exige contraseña fuerte; una de cliente, la normal de la tienda. */
function strongEnough(group: AbstractControl): ValidationErrors | null {
  const { email, password, role } = group.getRawValue() as { email: string; password: string; role: UserRoleName };
  return isPasswordValid(password, email, role !== 'CUSTOMER') ? null : { weak: true };
}

@Component({
  selector: 'app-user-modal',
  standalone: true,
  imports: [ReactiveFormsModule, ModalComponent, SelectComponent],
  templateUrl: './user-modal.component.html',
  styleUrl: './user-modal.component.scss',
})
export class UserModalComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AdminUsersService);
  private readonly notify = inject(NotificationService);

  readonly saved = output<void>();
  readonly cancelled = output<void>();

  readonly saving = signal(false);
  readonly showPassword = signal(false);

  readonly roleOptions: SelectOption[] = [
    { value: 'ADMIN', label: 'Administrador: todo el panel, menos las cuentas' },
    { value: 'SUPERADMIN', label: 'Super administrador: todo el panel y las cuentas' },
    { value: 'CUSTOMER', label: 'Cliente: solo compra en la tienda' },
  ];

  readonly form = this.fb.nonNullable.group(
    {
      email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
      password: ['', [Validators.required, Validators.maxLength(100)]],
      role: ['ADMIN' as UserRoleName, Validators.required],
    },
    { validators: strongEnough }
  );

  private readonly values = toSignal(this.form.valueChanges, { initialValue: this.form.getRawValue() });

  /** Requisitos de la contraseña según el tipo de cuenta elegido, marcados mientras se escribe. */
  readonly checks = computed(() => {
    const v = this.values();
    return passwordChecks(v.password ?? '', v.email ?? '', v.role !== 'CUSTOMER');
  });

  generate(): void {
    this.form.controls.password.setValue(generatePassword(16));
    this.showPassword.set(true);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.saving.set(true);
    this.api.create({ email: value.email.trim(), password: value.password, role: value.role }).subscribe({
      next: () => {
        this.notify.success('Cuenta creada. Para que la persona elija su propia contraseña, usa «Enviar enlace de contraseña» en su fila.');
        this.saved.emit();
      },
      error: (error) => {
        this.saving.set(false);
        this.notify.error(httpErrorMessage(error));
      },
    });
  }
}
