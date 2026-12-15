import base64
import hashlib
import os
import platform
import secrets
import subprocess
import sys
import tkinter as tk
from tkinter import messagebox, simpledialog
from pathlib import Path

APP_NAME = "GREEMEOW!"
APP_VERSION = "1.0.1"
RUNTIME = "Sxk9hu"
DATA_DIR = Path(os.getenv("APPDATA", Path.home())) / "GREEMEOW"
ACCOUNT_FILE = DATA_DIR / "account.dat"

BG = "#0c0c0c"
PANEL = "#0c0c0c"
GREEN = "#cccccc"
TEXT = "#cccccc"
MUTED = "#aaaaaa"


def derive(password: str, salt: bytes) -> bytes:
    return hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 250_000)


def save_account(username: str, password: str) -> None:
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    salt = secrets.token_bytes(16)
    digest = derive(password, salt)
    ACCOUNT_FILE.write_text(
        username.strip() + "\n" + base64.b64encode(salt).decode() + "\n" +
        base64.b64encode(digest).decode(), encoding="utf-8"
    )


def verify(password: str) -> bool:
    try:
        username, salt64, digest64 = ACCOUNT_FILE.read_text(encoding="utf-8").splitlines()
        salt = base64.b64decode(salt64)
        expected = base64.b64decode(digest64)
        return secrets.compare_digest(derive(password, salt), expected)
    except (OSError, ValueError):
        return False


class Greemeow(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title(f"Command Prompt — {RUNTIME}")
        self.geometry("900x560")
        self.minsize(760, 500)
        self.configure(bg=BG)
        self.username = ""
        self._style()
        self.show_auth()

    def _style(self):
        self.option_add("*Font", ("Consolas", 10))
        self.option_add("*Background", BG)
        self.option_add("*Foreground", TEXT)

    def clear(self):
        for child in self.winfo_children():
            child.destroy()

    def show_auth(self):
        self.clear()
        first = not ACCOUNT_FILE.exists()
        box = tk.Frame(self, bg=PANEL, padx=34, pady=30)
        box.place(relx=.5, rely=.5, anchor="center", width=430)
        tk.Label(box, text=APP_NAME, fg=GREEN, bg=PANEL, font=("Consolas", 20)).pack(anchor="w")
        tk.Label(box, text=f"{RUNTIME} runtime  •  Windows desktop  •  v{APP_VERSION}",
                 fg=MUTED, bg=PANEL).pack(anchor="w", pady=(0, 22))
        tk.Label(box, text="Create your local account" if first else "Sign in",
                 fg=TEXT, bg=PANEL, font=("Consolas", 11)).pack(anchor="w")
        name = tk.Entry(box, bg="#0c0c0c", fg=TEXT, insertbackground=GREEN, relief="flat")
        if first:
            tk.Label(box, text="Username", fg=MUTED, bg=PANEL).pack(anchor="w", pady=(14, 4))
            name.pack(fill="x", ipady=9)
        else:
            name.insert(0, ACCOUNT_FILE.read_text(encoding="utf-8").splitlines()[0])
        tk.Label(box, text="Password", fg=MUTED, bg=PANEL).pack(anchor="w", pady=(14, 4))
        password = tk.Entry(box, show="•", bg="#19291f", fg=TEXT, insertbackground=GREEN, relief="flat")
        password.pack(fill="x", ipady=9)
        confirm = None
        if first:
            tk.Label(box, text="Confirm password", fg=MUTED, bg=PANEL).pack(anchor="w", pady=(14, 4))
            confirm = tk.Entry(box, show="•", bg="#19291f", fg=TEXT, insertbackground=GREEN, relief="flat")
            confirm.pack(fill="x", ipady=9)
        status = tk.Label(box, text="", fg="#ff8b8b", bg=PANEL)
        status.pack(anchor="w", pady=8)

        def submit():
            pwd = password.get()
            if first:
                if len(name.get().strip()) < 3:
                    status.config(text="Username must contain at least 3 characters."); return
                if len(pwd) < 8:
                    status.config(text="Use a password with at least 8 characters."); return
                if pwd != confirm.get():
                    status.config(text="Passwords do not match."); return
                save_account(name.get(), pwd)
                self.username = name.get().strip()
                self.show_terminal()
            elif verify(pwd):
                self.username = name.get().strip()
                self.show_terminal()
            else:
                password.delete(0, "end")
                status.config(text="Incorrect password.")

        tk.Button(box, text="CREATE ACCOUNT" if first else "SIGN IN", command=submit,
                  bg="#c0c0c0", fg="#000000", activebackground="#ffffff",
                  relief="flat", padx=14, pady=10).pack(fill="x", pady=(8, 0))
        password.bind("<Return>", lambda _e: submit())

    def show_terminal(self):
        self.clear()
        header = tk.Frame(self, bg=PANEL, padx=18, pady=14)
        header.pack(fill="x")
        tk.Label(header, text="Microsoft Windows [Command Prompt]", bg=PANEL, fg=TEXT,
                 font=("Consolas", 12)).pack(side="left")
        tk.Label(header, text=f"{RUNTIME}  •  v{APP_VERSION}  •  {self.username}",
                 bg=PANEL, fg=MUTED).pack(side="right")
        bar = tk.Frame(self, bg=BG, padx=14, pady=8)
        bar.pack(fill="x")
        tk.Label(bar, text=" ", bg=BG, fg=GREEN).pack(side="left")
        tk.Button(bar, text="Sign out", command=self.show_auth, bg=PANEL, fg=TEXT,
                  relief="flat").pack(side="right")
        self.output = tk.Text(self, bg="#0c0c0c", fg=TEXT, insertbackground=GREEN,
                              font=("Consolas", 10), relief="flat", padx=14, pady=12,
                              wrap="word", state="disabled")
        self.output.pack(fill="both", expand=True, padx=14, pady=(0, 10))
        row = tk.Frame(self, bg=BG, padx=14, pady=12)
        row.pack(fill="x")
        tk.Label(row, text="sxk9hu $", fg=GREEN, bg=BG,
                 font=("Cascadia Mono", 10, "bold")).pack(side="left")
        self.entry = tk.Entry(row, bg="#0c0c0c", fg=TEXT, insertbackground=TEXT,
                              relief="flat", font=("Cascadia Mono", 10))
        self.entry.pack(side="left", fill="x", expand=True, padx=8, ipady=9)
        tk.Button(row, text="RUN", command=self.execute, bg="#c0c0c0", fg="#000000",
                  relief="flat", padx=18).pack(side="right")
        self.entry.bind("<Return>", lambda _e: self.execute())
        self.write(f"Microsoft Windows [Version {platform.version()}]\n(c) Microsoft Corporation. All rights reserved.\n\nGREEMEOW! Sxk9hu runtime\nType help for app commands.\n")

    def write(self, value):
        self.output.configure(state="normal")
        self.output.insert("end", value.rstrip() + "\n")
        self.output.see("end")
        self.output.configure(state="disabled")

    def execute(self):
        command = self.entry.get().strip()
        self.entry.delete(0, "end")
        if not command:
            return
        self.write(f"C:\\Users\\{self.username}> {command}")
        low = command.lower()
        if low in ("clear", "cls"):
            self.output.configure(state="normal"); self.output.delete("1.0", "end"); self.output.configure(state="disabled")
            return
        if low == "help":
            self.write("help | clear | apk --info | whoami | pwd | uname -a | ssh user@host | <CMD or PowerShell command>")
            return
        if low == "apk --info":
            self.write(f"{APP_NAME}\nVersion: {APP_VERSION}\nRuntime: {RUNTIME}\nPlatform: Windows\nUser: {self.username}\nShell: cmd.exe / PowerShell\nArchitecture: {platform.machine()}\n")
            return
        if low == "whoami":
            command = "whoami"
        if low == "pwd":
            command = "cd"
        if low == "uname -a":
            command = "systeminfo"
        if low.startswith("sudo "):
            password = simpledialog.askstring("Sxk9hu authorization", "Enter your GREEMEOW account password:", show="•", parent=self)
            if password is None or not verify(password):
                self.write("sudo: authorization failed.")
                return
            raw = command[5:].strip()
            if not raw:
                self.write("Usage: sudo <command>"); return
            try:
                subprocess.Popen(["powershell.exe", "-NoProfile", "-Command",
                                  "Start-Process", "cmd.exe", "-Verb", "RunAs", "-ArgumentList",
                                  "'/c " + raw.replace("'", "''") + "'"])
                self.write("Requested Windows UAC elevation. Approve the Windows prompt if trusted.")
            except OSError as exc:
                self.write(f"sudo error: {exc}")
            return
        try:
            shell = ["cmd.exe", "/d", "/s", "/c", command]
            if command.lower().startswith("ps:"):
                shell = ["powershell.exe", "-NoProfile", "-Command", command[3:].strip()]
            result = subprocess.run(shell, capture_output=True, text=True, timeout=120,
                                    errors="replace", cwd=str(Path.home()))
            self.write(result.stdout or "")
            if result.stderr:
                self.write(result.stderr)
            self.write(f"[exit {result.returncode}]")
        except subprocess.TimeoutExpired:
            self.write("Command timed out after 120 seconds.")
        except OSError as exc:
            self.write(f"Execution error: {exc}")


if __name__ == "__main__":
    Greemeow().mainloop()
