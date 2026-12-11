import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  BookOpen,
  Brain,
  ClipboardCheck,
  FileUp,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Settings,
  TrendingUp,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const Layout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const isStaff = user?.role === 'ADMIN' || user?.role === 'LECTURER';

  const navItems = isStaff
    ? [
        { to: '/admin', label: 'Admin Overview', icon: LayoutDashboard },
        { to: '/admin/academics', label: 'Academic Catalog', icon: Settings },
        { to: '/admin/materials', label: 'Learning Materials (RAG)', icon: FileUp },
        { to: '/subjects', label: 'Browse Subjects', icon: BookOpen },
        { to: '/teach', label: 'AI Teacher Sandbox', icon: Brain },
      ]
    : [
        { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
        { to: '/subjects', label: 'My Subjects', icon: BookOpen },
        { to: '/teach', label: 'AI Teacher', icon: Brain },
        { to: '/quizzes', label: 'Quizzes & Exam Prep', icon: ClipboardCheck },
        { to: '/progress', label: 'Learning Progress', icon: TrendingUp },
      ];

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-900 text-slate-100 flex flex-col shrink-0">
        <Link to={isStaff ? '/admin' : '/dashboard'} className="flex items-center gap-2.5 px-5 py-5 border-b border-slate-800">
          <div className="h-9 w-9 rounded-lg bg-indigo-600 flex items-center justify-center shadow-sm">
            <GraduationCap className="h-5 w-5 text-white" />
          </div>
          <div>
            <div className="font-semibold text-sm tracking-tight text-white">AI University Teacher</div>
            <div className="text-[11px] text-slate-400">RAG Academic Assistant</div>
          </div>
        </Link>

        <nav className="flex-1 px-3 py-4 space-y-1">
          {navItems.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/admin' || to === '/dashboard'}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon className="h-4 w-4 shrink-0" />
              {label}
            </NavLink>
          ))}
        </nav>

        {user && (
          <div className="p-4 border-t border-slate-800 space-y-3">
            <div className="rounded-lg bg-slate-800/80 p-3">
              <div className="text-sm font-medium text-white truncate">{user.fullName}</div>
              <div className="text-xs text-slate-400 truncate">{user.email}</div>
              <div className="mt-2 flex flex-wrap gap-1.5">
                <span className="inline-flex items-center rounded bg-indigo-500/20 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-indigo-300">
                  {user.role}
                </span>
                {user.role === 'STUDENT' && (
                  <span className="inline-flex items-center rounded bg-emerald-500/20 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-emerald-300">
                    {user.knowledgeLevel}
                  </span>
                )}
              </div>
            </div>
            <button
              onClick={handleLogout}
              className="w-full flex items-center justify-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-xs font-medium text-slate-300 hover:bg-slate-800 hover:text-white cursor-pointer"
            >
              <LogOut className="h-3.5 w-3.5" />
              Sign Out
            </button>
          </div>
        )}
      </aside>

      {/* Main Content */}
      <main className="flex-1 min-w-0 flex flex-col">
        <div className="flex-1 p-6 lg:p-8 max-w-7xl w-full mx-auto">{children}</div>
      </main>
    </div>
  );
};
