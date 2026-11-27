# Setup Guide for Campus Intellect Dashboard

## Prerequisites

- Node.js (v18 or higher)
- npm (v9 or higher) or yarn

## Installation Steps

1. **Navigate to the UI directory:**
   ```bash
   cd UI
   ```

2. **Install dependencies:**
   ```bash
   npm install
   ```

3. **Start the development server:**
   ```bash
   npm start
   ```

4. **Open your browser:**
   Navigate to `http://localhost:4200/`

## Project Structure

```
UI/
├── src/
│   ├── app/
│   │   ├── components/          # Feature components
│   │   │   ├── dashboard/       # Main dashboard
│   │   │   ├── header/         # Header component
│   │   │   ├── toppers/        # Toppers display
│   │   │   └── performance-chart/ # Performance charts
│   │   ├── models/             # TypeScript interfaces
│   │   ├── services/           # Angular services
│   │   └── shared/             # Shared components
│   ├── assets/                 # Static assets
│   ├── styles.scss            # Global styles
│   └── index.html             # Entry point
├── package.json
└── angular.json
```

## Features Implemented

✅ **Dashboard Overview**
- Institute information display
- Statistics cards (Teachers, Students, Departments, Classes)
- Performance metrics
- Pass percentage tracking

✅ **Toppers Section**
- Top performers from last 5 years
- Percentage and marks display
- Academic year and class information

✅ **Performance Chart**
- 5-year performance visualization
- Bar chart with pass percentages
- Detailed metrics per year

✅ **Responsive Design**
- Mobile-friendly layout
- Tablet optimization
- Desktop experience

## Current Data Source

The application currently uses **hardcoded data** in `dashboard.service.ts`. This makes it easy to:
- Test the UI without backend
- See the design in action
- Replace with API calls later

## Connecting to Backend

To connect to your Spring Boot backend:

1. **Update `dashboard.service.ts`:**
   ```typescript
   import { HttpClient } from '@angular/common/http';
   
   constructor(private http: HttpClient) {}
   
   getDashboardData(): Observable<DashboardData> {
     return this.http.get<DashboardData>('http://localhost:8080/api/dashboard');
   }
   ```

2. **Create backend endpoints:**
   - Dashboard statistics endpoint
   - Toppers endpoint (filtered by academic year)
   - Performance metrics endpoint

3. **Configure CORS** in your Spring Boot application:
   ```java
   @CrossOrigin(origins = "http://localhost:4200")
   ```

## Available Scripts

- `npm start` - Start development server
- `npm run build` - Build for production
- `npm test` - Run tests (when configured)

## Troubleshooting

**Port already in use:**
```bash
ng serve --port 4201
```

**Module not found errors:**
```bash
rm -rf node_modules package-lock.json
npm install
```

**Build errors:**
- Check Node.js version (should be 18+)
- Clear Angular cache: `rm -rf .angular`

## Next Steps

1. Connect to your backend API
2. Add authentication/authorization
3. Add more detailed analytics
4. Implement data export features
5. Add real-time updates

