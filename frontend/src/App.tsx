import { useEffect, useState } from 'react';
import { loadSession, saveSession } from './api/client';
import AuthForm from './components/AuthForm';
import Workspace from './components/Workspace';
import type { Session } from './types';

export default function App() {
  const [session, setSession] = useState<Session | null>(loadSession);

  useEffect(() => {
    const onLogout = () => setSession(null);
    window.addEventListener('taskflow:logout', onLogout);
    return () => window.removeEventListener('taskflow:logout', onLogout);
  }, []);

  const signIn = (s: Session) => {
    saveSession(s);
    setSession(s);
  };
  const signOut = () => {
    saveSession(null);
    setSession(null);
  };

  return session ? <Workspace session={session} onSignOut={signOut} /> : <AuthForm onSignedIn={signIn} />;
}
