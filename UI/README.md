# Campus Intellect - Institute Dashboard UI

A modern, responsive Angular dashboard for managing and viewing institute data including teachers, students, performance metrics, and toppers.

## Features

- **Institute Dashboard**: Comprehensive overview of institute statistics
- **Statistics Cards**: Visual representation of key metrics (teachers, students, departments, classes)
- **Performance Metrics**: 5-year performance chart with detailed statistics
- **Toppers Display**: Showcase of top performers from the last 5 years
- **Responsive Design**: Works seamlessly on desktop, tablet, and mobile devices
- **Modern UI**: Clean, professional design with smooth animations

## Project Structure

```
UI/
├── src/
│   ├── app/
│   │   ├── components/
│   │   │   ├── dashboard/          # Main dashboard component
│   │   │   ├── header/             # Header component
│   │   │   ├── toppers/            # Toppers display component
│   │   │   └── performance-chart/  # Performance metrics component
│   │   ├── models/                 # TypeScript interfaces/models
│   │   ├── services/               # Angular services
│   │   ├── shared/                 # Shared components
│   │   │   └── components/
│   │   │       └── stats-card/     # Reusable statistics card
│   │   ├── app.module.ts           # Root module
│   │   └── app-routing.module.ts   # Routing configuration
│   ├── styles.scss                 # Global styles
│   └── index.html                  # Entry HTML file
├── package.json
├── tsconfig.json
└── angular.json
```

## Installation

1. Install dependencies:
```bash
npm install
```

## Development

Run the development server:
```bash
npm start
```

Navigate to `http://localhost:4200/` in your browser.

## Building

Build for production:
```bash
npm run build
```

The build artifacts will be stored in the `dist/` directory.

## Current Data

The application currently uses **hardcoded data** for demonstration purposes. The data includes:

- Institute information
- Statistics (teachers, students, departments, classes)
- Top performers from 2020-2024
- Performance metrics for the last 5 years

## Making Data Dynamic

To connect to your backend API:

1. Update `dashboard.service.ts` to make HTTP calls:
```typescript
import { HttpClient } from '@angular/common/http';

constructor(private http: HttpClient) {}

getDashboardData(): Observable<DashboardData> {
  return this.http.get<DashboardData>('http://your-api-url/api/dashboard');
}
```

2. Update the service methods to call your backend endpoints:
   - `/Institution/findByUniqueId` - Get institute data
   - Create endpoints for statistics, toppers, and performance metrics

3. Configure CORS in your Spring Boot backend if needed.

## Components

### Dashboard Component
Main component that displays all statistics and metrics.

### Stats Card Component
Reusable component for displaying statistics with icons and colors.

### Toppers Component
Displays top performers from the last 5 years with rankings and percentages.

### Performance Chart Component
Shows performance metrics with bar charts and detailed statistics.

## Styling

The project uses SCSS for styling with:
- Modern color scheme
- Responsive grid layouts
- Smooth animations and transitions
- Material Icons integration

## Technologies

- Angular 17
- TypeScript
- SCSS
- RxJS
- Material Icons

## Future Enhancements

- Connect to backend API
- Add authentication
- Add more detailed analytics
- Export reports functionality
- Real-time updates

