import { Navigate, Route, Routes } from "react-router-dom";

import AuthPage from "./pages/auth/AuthPage";
import Dashboard from "./pages/dashboard/Dashboard";
import Analytics from "./pages/analytics/Analytics";
import Applications from "./pages/applications/Applications";
import ApplicationDetails from "./pages/applications/ApplicationDetails";
import Companies from "./pages/companies/Companies";
import CompanyDetails from "./pages/companies/CompanyDetails";
import Interviews from "./pages/interviews/Interviews";
import Documents from "./pages/documents/Documents";
import Reminders from "./pages/reminders/Reminders";
import Settings from "./pages/settings/Settings";

import ProtectedRoute from "./components/auth/ProtectedRoute";

function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/login" replace />} />

      <Route path="/login" element={<AuthPage />} />
      <Route path="/register" element={<AuthPage />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/analytics" element={<Analytics />} />

        <Route path="/applications" element={<Applications />} />
        <Route
          path="/applications/:applicationId"
          element={<ApplicationDetails />}
        />

        <Route path="/companies" element={<Companies />} />
        <Route path="/companies/:companyId" element={<CompanyDetails />} />

        <Route path="/interviews" element={<Interviews />} />
        <Route path="/reminders" element={<Reminders />} />
        <Route path="/documents" element={<Documents />} />
        <Route path="/settings" element={<Settings />} />
      </Route>

      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}

export default App;
