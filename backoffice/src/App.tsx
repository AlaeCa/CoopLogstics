import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { BackofficeProvider } from './context/BackofficeContext';
import { CooperativesPage } from './pages/CooperativesPage';
import { CostAllocationPage } from './pages/CostAllocationPage';
import { DashboardPage } from './pages/DashboardPage';
import { DeliveriesPage } from './pages/DeliveriesPage';
import { DriversPage } from './pages/DriversPage';
import { FleetPage } from './pages/FleetPage';
import { OrdersPage } from './pages/OrdersPage';
import { RoutesPage } from './pages/RoutesPage';
import { SettingsPage } from './pages/SettingsPage';
import { SimulationsPage } from './pages/SimulationsPage';
import { ValidationsPage } from './pages/ValidationsPage';

export function App() {
  return (
    <BackofficeProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/cooperatives" element={<CooperativesPage />} />
            <Route path="/orders" element={<OrdersPage />} />
            <Route path="/fleet" element={<FleetPage />} />
            <Route path="/drivers" element={<DriversPage />} />
            <Route path="/simulations" element={<SimulationsPage />} />
            <Route path="/routes" element={<RoutesPage />} />
            <Route path="/validations" element={<ValidationsPage />} />
            <Route path="/cost-allocation" element={<CostAllocationPage />} />
            <Route path="/deliveries" element={<DeliveriesPage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </BackofficeProvider>
  );
}

export default App;
