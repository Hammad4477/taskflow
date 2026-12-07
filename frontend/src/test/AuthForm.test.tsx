import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import AuthForm from '../components/AuthForm';

afterEach(() => vi.restoreAllMocks());

describe('AuthForm', () => {
  it('signs in and passes the token up', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ accessToken: 'jwt-123', displayName: 'Hammad' }), { status: 200 }),
    );
    const onSignedIn = vi.fn();
    render(<AuthForm onSignedIn={onSignedIn} />);

    await userEvent.type(screen.getByLabelText('Email'), 'hammad@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'secret-pass-1');
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(onSignedIn).toHaveBeenCalledWith({ token: 'jwt-123', displayName: 'Hammad' });
  });

  it('shows the server error message', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ detail: 'Invalid email or password' }), { status: 401 }),
    );
    render(<AuthForm onSignedIn={vi.fn()} />);

    await userEvent.type(screen.getByLabelText('Email'), 'x@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-pass');
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
  });

  it('switches to the register form', async () => {
    render(<AuthForm onSignedIn={vi.fn()} />);
    await userEvent.click(screen.getByRole('button', { name: /create an account/i }));
    expect(screen.getByLabelText('Name')).toBeInTheDocument();
  });
});
