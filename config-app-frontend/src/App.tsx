import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import MainLayout from './components/common/MainLayout';
import PartnerListPage from './pages/partners/PartnerListPage';
import ProductListPage from './pages/products/ProductListPage';
import ProductDetailPage from './pages/products/ProductDetailPage';
import ParameterListPage from './pages/parameters/ParameterListPage';
import RuleListPage from './pages/rules/RuleListPage';
import RuleFormPage from './pages/rules/RuleFormPage';
import RuleOverviewPage from './pages/overview/RuleOverviewPage';
import RuleVersionHistory from './pages/rules/RuleVersionHistory';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<MainLayout />}>
          <Route index element={<Navigate to="/partners" replace />} />
          <Route path="partners" element={<PartnerListPage />} />
          <Route path="products" element={<ProductListPage />} />
          <Route path="products/:productId" element={<ProductDetailPage />} />
          <Route path="parameters" element={<ParameterListPage />} />
          <Route path="products/:productId/rules" element={<RuleListPage />} />
          <Route path="products/:productId/rules/new" element={<RuleFormPage />} />
          <Route path="products/:productId/rules/:ruleId/edit" element={<RuleFormPage />} />
          <Route path="products/:productId/rules/overview" element={<RuleOverviewPage />} />
          <Route path="products/:productId/rules/:ruleId/versions" element={<RuleVersionHistory />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}

export default App;
