import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import Navbar from './components/Navbar.jsx';
import Home from './pages/Home.jsx';
import Stories from './pages/Stories.jsx';
import StoryDetail from './pages/StoryDetail.jsx';
import Quotes from './pages/Quotes.jsx';
import Memes from './pages/Memes.jsx';
import { Login, Register, Forgot } from './pages/Auth.jsx';
import Library from './pages/Library.jsx';
import Admin from './pages/Admin.jsx';
import Profile from './pages/Profile.jsx';
import { useApp } from './context/AppContext.jsx';

function Protected({ children, admin }) {
  const { user, ready, t } = useApp();
  const loc = useLocation();
  if (!ready) return null;
  if (!user) return <Navigate to="/login" replace state={{ from: loc.pathname + loc.search, notice: t('signinToRead') }} />;
  if (admin && user.role !== 'ROLE_ADMIN') return <Navigate to="/" replace />;
  return children;
}

export default function App() {
  const { t } = useApp();
  return (
    <>
      <Navbar />
      <main className="container">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/stories" element={<Protected><Stories /></Protected>} />
          <Route path="/stories/:id" element={<Protected><StoryDetail /></Protected>} />
          <Route path="/quotes" element={<Protected><Quotes /></Protected>} />
          <Route path="/memes" element={<Protected><Memes /></Protected>} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/forgot" element={<Forgot />} />
          <Route path="/library" element={<Protected><Library /></Protected>} />
          <Route path="/profile" element={<Protected><Profile /></Protected>} />
          <Route path="/admin" element={<Protected admin><Admin /></Protected>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <footer className="footer">{t('footer')}</footer>
    </>
  );
}
