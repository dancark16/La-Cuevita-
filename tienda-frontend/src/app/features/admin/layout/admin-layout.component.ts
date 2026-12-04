import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { ChangePasswordModalComponent } from '../../../shared/components/change-password/change-password-modal.component';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  /** Solo lo ve el Super administrador. */
  superOnly?: boolean;
}

@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ChangePasswordModalComponent],
  templateUrl: './admin-layout.component.html',
  styleUrl: './admin-layout.component.scss',
})
export class AdminLayoutComponent {
  private readonly auth = inject(AuthService);

  readonly user = this.auth.user;
  readonly menuOpen = signal(false);
  readonly changePasswordOpen = signal(false);

  /** Un Administrador no ve Cuentas: eso es solo del Super administrador. */
  readonly visibleItems = computed(() => this.navItems.filter((item) => !item.superOnly || this.auth.isSuperAdmin()));
  readonly roleLabel = computed(() => (this.auth.isSuperAdmin() ? 'Super administrador' : 'Administrador'));

  readonly navItems: NavItem[] = [
    { label: 'Dashboard', icon: 'dashboard', route: '/admin/dashboard' },
    { label: 'Categorías', icon: 'category', route: '/admin/categorias' },
    { label: 'Productos', icon: 'checkroom', route: '/admin/productos' },
    { label: 'Pedidos', icon: 'receipt_long', route: '/admin/pedidos' },
    { label: 'Importar Excel', icon: 'upload_file', route: '/admin/importar' },
    { label: 'Tallas y colores', icon: 'palette', route: '/admin/atributos' },
    { label: 'Cuentas', icon: 'group', route: '/admin/usuarios', superOnly: true },
    { label: 'Configuración', icon: 'settings', route: '/admin/configuracion' },
  ];

  toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }

  logout(): void {
    this.auth.logout();
  }
}
