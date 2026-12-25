import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';

interface UnsavedChangesContextValue {
  hasUnsaved: boolean;
  sourceLabel: string | null;
  setUnsaved: (dirty: boolean, label?: string) => void;
}

const UnsavedChangesContext = createContext<UnsavedChangesContextValue>({
  hasUnsaved: false,
  sourceLabel: null,
  setUnsaved: () => {},
});

export function UnsavedChangesProvider({ children }: { children: React.ReactNode }) {
  const [state, setState] = useState<{ dirty: boolean; label: string | null }>({
    dirty: false,
    label: null,
  });

  const setUnsaved = useCallback((dirty: boolean, label?: string) => {
    setState((prev) => {
      const nextLabel = dirty ? (label ?? null) : null;
      if (prev.dirty === dirty && prev.label === nextLabel) return prev;
      return { dirty, label: nextLabel };
    });
  }, []);

  useEffect(() => {
    if (!state.dirty) return;
    const onBeforeUnload = (e: BeforeUnloadEvent) => {
      e.preventDefault();
      e.returnValue = '';
    };
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => window.removeEventListener('beforeunload', onBeforeUnload);
  }, [state.dirty]);

  const value = useMemo<UnsavedChangesContextValue>(
    () => ({
      hasUnsaved: state.dirty,
      sourceLabel: state.label,
      setUnsaved,
    }),
    [state.dirty, state.label, setUnsaved]
  );

  return (
    <UnsavedChangesContext.Provider value={value}>
      {children}
    </UnsavedChangesContext.Provider>
  );
}

export function useUnsavedChanges() {
  return useContext(UnsavedChangesContext);
}
