import { Component, OnInit } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { AuthService, LoginRequest } from '../../../services/auth.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss']
})
export class LoginComponent implements OnInit {
  credentials: LoginRequest = {
    username: '',
    password: ''
  };
  
  // Support both username and email login
  loginType: 'username' | 'email' = 'email';
  
  isLoading = false;
  errorMessage = '';
  showPassword = false;
  showForgotPassword = false;
  forgotPasswordEmail = '';
  forgotPasswordMessage = '';
  forgotPasswordLoading = false;

  constructor(
    private authService: AuthService,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.navigateAfterLogin();
    }
  }

  private navigateAfterLogin(): void {
    const returnUrl = this.route.snapshot.queryParams['returnUrl'];
    if (returnUrl && returnUrl.startsWith('/')) {
      this.router.navigateByUrl(returnUrl).catch(() => this.router.navigate(['/dashboard']));
    } else {
      this.router.navigate(['/dashboard']);
    }
  }

  onSubmit(): void {
    if (!this.credentials.username || !this.credentials.password) {
      this.errorMessage = 'Please enter both username and password';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.login(this.credentials).subscribe({
      next: (response) => {
        this.isLoading = false;
        // If user needs to update profile, show profile popup
        if (response.needsUpdate) {
          const returnUrl = this.route.snapshot.queryParams['returnUrl'];
          const target = returnUrl && returnUrl.startsWith('/') ? returnUrl : '/dashboard';
          this.router.navigateByUrl(target).then(() => {
            setTimeout(() => {
              const event = new CustomEvent('showProfilePopup', { detail: { needsUpdate: true } });
              window.dispatchEvent(event);
            }, 500);
          }).catch(() => this.router.navigate(['/dashboard']));
        } else {
          this.navigateAfterLogin();
        }
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error.message || 'Login failed. Please check your credentials.';
      }
    });
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  onForgotPassword(): void {
    if (!this.forgotPasswordEmail || !this.forgotPasswordEmail.trim()) {
      this.forgotPasswordMessage = 'Please enter your registered email address.';
      return;
    }
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(this.forgotPasswordEmail.trim())) {
      this.forgotPasswordMessage = 'Please enter a valid email address.';
      return;
    }
    this.forgotPasswordLoading = true;
    this.forgotPasswordMessage = '';
    this.authService.forgotPassword(this.forgotPasswordEmail.trim()).subscribe({
      next: () => {
        this.forgotPasswordLoading = false;
        this.forgotPasswordMessage = 'If this email is registered, you will receive a password reset email. Please check your Spam/Junk folder if you don\'t see it in your inbox.';
        this.showForgotPassword = false;
        this.forgotPasswordEmail = '';
      },
      error: (err) => {
        this.forgotPasswordLoading = false;
        this.forgotPasswordMessage = err.message || 'Failed to send password reset.';
      }
    });
  }
}
