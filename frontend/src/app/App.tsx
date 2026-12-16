import { Route, Routes } from 'react-router-dom';
import { AppLayout } from './AppLayout';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { toolUiRegistry } from '../features/dashboard/toolUiRegistry';
import { NotFoundPage } from '../features/shared/NotFoundPage';

const passportPhotoRoute = toolUiRegistry['passport-photo-maker'];
const PassportPhotoComponent = passportPhotoRoute.component;

export default function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path="/" element={<DashboardPage />} />
        <Route path={passportPhotoRoute.route} element={<PassportPhotoComponent />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
