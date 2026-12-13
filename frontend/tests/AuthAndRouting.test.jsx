import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import LoginPage from '../src/pages/LoginPage';
import SignupPage from '../src/pages/SignupPage';
import ProtectedRoute from '../src/routes/ProtectedRoute';
import { AuthContext } from '../src/context/authContextValue';

function renderWithAuth(ui, authValue = {}, initialEntries = ['/']) {
  const value = {
    user: null,
    token: null,
    isAuthenticated: false,
    loading: false,
    login: vi.fn(),
    signup: vi.fn(),
    logout: vi.fn(),
    setUser: vi.fn(),
    refreshProfile: vi.fn(),
    ...authValue,
  };

  return render(
    <AuthContext.Provider value={value}>
      <MemoryRouter initialEntries={initialEntries}>{ui}</MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('Authentication forms and ProtectedRoute', () => {
  it('validates login inputs and renders API error messages', async () => {
    const user = userEvent.setup();
    const loginMock = vi.fn().mockRejectedValue({
      response: { data: { message: 'Invalid email or password.' } },
    });

    renderWithAuth(
      <Routes>
        <Route path="/login" element={<LoginPage />} />
      </Routes>,
      { login: loginMock },
      ['/login']
    );

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(screen.getByRole('alert')).toHaveTextContent(
      /enter both your email and password/i
    );

    await user.type(screen.getByLabelText(/email address/i), 'test@example.com');
    await user.type(screen.getByLabelText(/^password$/i), 'WrongPass@123');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Invalid email or password.');
    });
    expect(loginMock).toHaveBeenCalledWith({
      email: 'test@example.com',
      password: 'WrongPass@123',
    });
  });

  it('enforces password strength requirements on signup', async () => {
    const user = userEvent.setup();
    const signupMock = vi.fn();

    renderWithAuth(
      <Routes>
        <Route path="/signup" element={<SignupPage />} />
      </Routes>,
      { signup: signupMock },
      ['/signup']
    );

    await user.type(screen.getByLabelText(/full name/i), 'Aarav Mehta');
    await user.type(screen.getByLabelText(/email address/i), 'aarav@example.com');
    await user.type(screen.getByLabelText(/^password$/i), 'weak');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    expect(screen.getByRole('alert')).toHaveTextContent(/stronger password/i);
    expect(signupMock).not.toHaveBeenCalled();
  });

  it('redirects unauthenticated users from protected routes to login', () => {
    renderWithAuth(
      <Routes>
        <Route path="/login" element={<div>Login Screen</div>} />
        <Route element={<ProtectedRoute />}>
          <Route path="/dashboard" element={<div>Private Dashboard</div>} />
        </Route>
      </Routes>,
      { isAuthenticated: false, loading: false },
      ['/dashboard']
    );

    expect(screen.getByText('Login Screen')).toBeInTheDocument();
    expect(screen.queryByText('Private Dashboard')).not.toBeInTheDocument();
  });
});
