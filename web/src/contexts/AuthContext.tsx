import {
  createContext,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react';
import type { User } from 'firebase/auth';
import {
  getFriendlyAuthError,
  resetUserPassword,
  signInWithEmail,
  signOutUser,
  subscribeToAuthState,
} from '../services/authService';
import { getUserProfile } from '../services/userService';
import type { UserProfile, UserRole } from '../types/models';

interface AuthContextValue {
  user: User | null;
  profile: UserProfile | null;
  role: UserRole | null;
  loading: boolean;
  authError: string | null;
  clearAuthError: () => void;
  signIn: (email: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
  resetPassword: (email: string) => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

/**
 * Provides authentication state, the Firestore user profile, and auth actions
 * to the entire React tree.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [authError, setAuthError] = useState<string | null>(null);

  useEffect(() => {
    const unsubscribe = subscribeToAuthState(async (firebaseUser) => {
      if (!firebaseUser) {
        setUser(null);
        setProfile(null);
        setLoading(false);
        return;
      }

      setLoading(true);
      try {
        const userProfile = await getUserProfile(firebaseUser.uid);

        if (!userProfile) {
          setAuthError('Your user profile was not found. Please contact the administrator.');
          await signOutUser();
          setUser(null);
          setProfile(null);
          return;
        }

        // CLIENT and COURIER accounts are only for the mobile apps.
        if (userProfile.role === 'CLIENT' || userProfile.role === 'COURIER') {
          setAuthError('Please use the Wakelni mobile app');
          await signOutUser();
          setUser(null);
          setProfile(null);
          return;
        }

        setUser(firebaseUser);
        setProfile(userProfile);
      } catch (err) {
        setAuthError(getFriendlyAuthError(err));
        await signOutUser();
        setUser(null);
        setProfile(null);
      } finally {
        setLoading(false);
      }
    });

    return () => unsubscribe();
  }, []);

  const signIn = async (email: string, password: string) => {
    setAuthError(null);
    try {
      await signInWithEmail(email, password);
    } catch (err) {
      const message = getFriendlyAuthError(err);
      setAuthError(message);
      throw new Error(message);
    }
  };

  const signOut = async () => {
    setAuthError(null);
    await signOutUser();
  };

  const resetPassword = async (email: string) => {
    try {
      await resetUserPassword(email);
    } catch (err) {
      throw new Error(getFriendlyAuthError(err));
    }
  };

  const clearAuthError = () => setAuthError(null);

  return (
    <AuthContext.Provider
      value={{
        user,
        profile,
        role: profile?.role ?? null,
        loading,
        authError,
        clearAuthError,
        signIn,
        signOut,
        resetPassword,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

/**
 * Hook to access AuthContext. Throws if used outside <AuthProvider>.
 */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

