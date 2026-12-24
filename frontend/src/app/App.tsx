import { Route, Routes } from 'react-router-dom';
import { AppLayout } from './AppLayout';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { toolUiRegistry } from '../features/dashboard/toolUiRegistry';
import { toolCatalog, type CatalogTool } from '../features/dashboard/toolCatalog';
import { NotFoundPage } from '../features/shared/NotFoundPage';

const passportPhotoTool = toolCatalog.find(
  (tool): tool is Extract<CatalogTool, { implementationStatus: 'implemented' }> =>
    tool.id === 'passport-photo-maker',
);
if (!passportPhotoTool) {
  throw new Error('The implemented Passport Photo Maker route is missing from the tool catalog.');
}
const passportPhotoRoute = passportPhotoTool.route;
const PassportPhotoComponent = toolUiRegistry['passport-photo-maker'].component;

export default function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path="/" element={<DashboardPage />} />
        <Route path={passportPhotoRoute} element={<PassportPhotoComponent />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
