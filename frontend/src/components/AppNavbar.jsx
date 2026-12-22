import { useState } from 'react';
import { Button, Container, Nav, NavDropdown, Navbar } from 'react-bootstrap';
import { Link, NavLink, useLocation, useNavigate } from 'react-router';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { ROLE_LABELS } from '../utils/format';
import BrandLogo from './BrandLogo';
import UserAvatar from './UserAvatar';

// Links shown to each role. The account (Mi perfil and Cerrar sesión) is in the menu of the user, and the pages of
// the administrator in the Administración menu, so the bar has few links on every screen.
const LINKS = {
  ANONYMOUS: [{ to: '/', label: 'Carta', end: true }],
  CUSTOMER: [
    { to: '/', label: 'Carta', end: true },
    { to: '/profile', label: 'Mis pedidos', end: true },
  ],
  EMPLOYEE: [
    { to: '/', label: 'Carta', end: true },
    { to: '/orders', label: 'Pedidos', end: true },
    { to: '/inventory', label: 'Inventario' },
  ],
  ADMIN: [
    { to: '/', label: 'Carta', end: true },
    { to: '/orders', label: 'Pedidos', end: true },
  ],
};

// Pages of the Administración menu
const ADMIN_LINKS = [
  { to: '/admin/products', label: 'Productos' },
  { to: '/admin/ingredients', label: 'Inventario' },
  { to: '/admin/users', label: 'Usuarios' },
  { to: '/admin/sales', label: 'Datos' },
  { to: '/admin/settings', label: 'Ajustes' },
];

export default function AppNavbar() {
  const { user, loading, logout } = useAuth();
  const { count } = useCart();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [expanded, setExpanded] = useState(false);
  const links = LINKS[user?.role ?? 'ANONYMOUS'];

  // Goes to the menu first: if the session were closed while a protected page is shown,
  // ProtectedRoute would send the user to the log in page instead.
  // React Router renders navigations as a low-priority transition: flushSync shows the menu at once,
  // so the protected page is no longer on screen when the user becomes null.
  async function handleLogout() {
    setExpanded(false);
    await navigate('/', { state: { message: 'Has cerrado sesión.' }, flushSync: true });
    await logout();
  }

  return (
    <Navbar expand="lg" sticky="top" className="app-navbar py-2" expanded={expanded} onToggle={setExpanded}>
      <Container>
        <Navbar.Brand as={Link} to="/" onClick={() => setExpanded(false)}>
          <BrandLogo />
        </Navbar.Brand>
        <Navbar.Toggle aria-controls="main-nav" label="Abrir menú" />
        <Navbar.Collapse id="main-nav">
          <Nav className="me-auto ms-lg-3 gap-1">
            {links.map((link) => (
              <Nav.Link key={link.to} as={NavLink} to={link.to} end={link.end} onClick={() => setExpanded(false)}>
                {link.label}
              </Nav.Link>
            ))}
            {user?.role === 'ADMIN' && (
              <NavDropdown
                id="admin-menu"
                title="Administración"
                active={pathname.startsWith('/admin')}
                className="nav-admin"
              >
                {ADMIN_LINKS.map((link) => (
                  <NavDropdown.Item key={link.to} as={NavLink} to={link.to} onClick={() => setExpanded(false)}>
                    {link.label}
                  </NavDropdown.Item>
                ))}
              </NavDropdown>
            )}
          </Nav>
          <Nav className="align-items-lg-center gap-2">
            {/* Units in the cart, with a link to the cart page */}
            <Link
              to="/cart"
              className="nav-cart"
              aria-label={`Carrito: ${count} ${count === 1 ? 'producto' : 'productos'}`}
              onClick={() => setExpanded(false)}
            >
              <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true" focusable="false">
                <path
                  d="M3 9h18l-2 10H5L3 9Zm5 0V7a4 4 0 0 1 8 0v2"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinejoin="round"
                />
              </svg>
              <span className="nav-cart-count" data-testid="cart-count">{count}</span>
            </Link>
            {/* Not shown on the log in page itself */}
            {!loading && !user && pathname !== '/login' && (
              <Button as={Link} to="/login" variant="primary" className="nav-login" onClick={() => setExpanded(false)}>
                Iniciar sesión
              </Button>
            )}
            {/* Menu of the user: the picture and the name open the role, the email, Mi perfil and Cerrar sesión */}
            {user && (
              <NavDropdown
                id="user-menu"
                align="end"
                className="nav-user"
                title={
                  <span className="nav-user-name" aria-label={`Menú de ${user.name}`}>
                    <UserAvatar user={user} />
                    <span className="user-name-text">{user.name}</span>
                  </span>
                }
              >
                <div className="nav-user-card">
                  <span className="nav-user-full-name">{[user.name, user.surname].filter(Boolean).join(' ')}</span>
                  <span className="nav-user-email">{user.email}</span>
                  <span className="role-badge">{ROLE_LABELS[user.role]}</span>
                </div>
                <NavDropdown.Divider />
                <NavDropdown.Item as={NavLink} to="/profile/settings" onClick={() => setExpanded(false)}>
                  Mi perfil
                </NavDropdown.Item>
                <NavDropdown.Item as="button" onClick={handleLogout}>
                  Cerrar sesión
                </NavDropdown.Item>
              </NavDropdown>
            )}
          </Nav>
        </Navbar.Collapse>
      </Container>
    </Navbar>
  );
}
