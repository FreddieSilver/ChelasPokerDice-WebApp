import { api } from "../api.ts";
import { useAuth } from "../AuthContext";
import "../styles/App.css";
import { useState } from "react";

export function InvitePage() {
  const { user } = useAuth();
  const [code, setCode] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const generateCode = async () => {
    setLoading(true);
    setError(null);
    setCopied(false);
    try {
      const invite = await api.getInviteCode();
      setCode(invite.code);
    } catch (err: any) {
      console.error("Failed to generate invite:", err);
      setError(err?.message ?? "Failed to generate invitation code.");
    } finally {
      setLoading(false);
    }
  };

  const copyToClipboard = async () => {
    if (!code) return;
    setError(null);
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(code);
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
        return;
      }
      const input = document.getElementById("invite-code") as HTMLInputElement | null;
      if (input) {
        input.focus();
        input.select();
        setError("Your browser prevents automatic copying. Press Ctrl+C (or ⌘+C) to copy the code.");
        return;
      }
      setError("Clipboard API not available and manual copy failed.");
      return;
    } catch (err) {
      console.error("Copy failed:", err);
      setError("Failed to copy to clipboard. Please copy manually.");
    }
  };

  const primaryAction = async () => {
    if (!code) await generateCode();
    else await copyToClipboard();
  };

  return (
    <div className="invite-page-container">
      <h2>Invitations Code Creator</h2>

      {!user && (
        <div role="alert" className="invite-error">
          You must be logged in to create invitation codes.
        </div>
      )}

      <div className="invite-controls">
        <div className="invite-output">
          <div className="invite-code-row">
            <input
              id="invite-code"
              type="text"
              readOnly
              value={code ?? ""}
              placeholder="No code generated yet"
              className="invite-code-input"
              aria-live="polite"
            />
          </div>
          <button
              className="btn-primary"
              onClick={primaryAction}
              disabled={loading || (!code && !user)}
              aria-disabled={loading || (!code && !user)}
              aria-label={
                loading
                    ? "Generating invitation code"
                    : !code
                        ? "Generate invitation code"
                        : copied
                            ? `Invitation code ${code} copied`
                            : `Copy invitation code ${code}`
              }
          >
            {loading
                ? "Generating…"
                : !code
                    ? "Generate invitation code"
                    : copied
                        ? "Copied!"
                        : "Copy"}
          </button>
          {/* Accessible status for copy/manual instructions */}
          <div role="status" aria-live="polite" className="invite-status">
            {copied ? "Code copied to clipboard." : null}
          </div>

          {error && (
            <div role="alert" className="invite-error">
              {error}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}