import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import axiosClient from '../api/axiosClient';

const loadStoredUser = () => {
  try {
    const raw = localStorage.getItem('smartcampus_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
};

const storedToken = localStorage.getItem('smartcampus_token');
const storedUser = loadStoredUser();

export const loginUser = createAsyncThunk(
  'auth/loginUser',
  async (credentials, { rejectWithValue }) => {
    try {
      const { data } = await axiosClient.post('/auth/login', credentials);
      return data;
    } catch (error) {
      const message =
        error.response?.data?.message ||
        'Impossible de se connecter. Vérifiez vos identifiants.';
      return rejectWithValue(message);
    }
  }
);

const initialState = {
  user: storedUser,
  token: storedToken || null,
  role: storedUser?.role || null,
  isAuthenticated: Boolean(storedToken && storedUser),
  loading: false,
  error: null,
};

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials(state, action) {
      const { token, ...userProfile } = action.payload;
      state.user = userProfile;
      state.token = token;
      state.role = userProfile.role || null;
      state.isAuthenticated = Boolean(token);
      state.error = null;
      localStorage.setItem('smartcampus_token', token);
      localStorage.setItem('smartcampus_user', JSON.stringify(userProfile));
    },
    logout(state) {
      state.user = null;
      state.token = null;
      state.role = null;
      state.isAuthenticated = false;
      state.loading = false;
      state.error = null;
      localStorage.removeItem('smartcampus_token');
      localStorage.removeItem('smartcampus_user');
    },
    clearError(state) {
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(loginUser.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(loginUser.fulfilled, (state, action) => {
        const { token, id, nom, prenom, email, role } = action.payload;
        const userProfile = { id, nom, prenom, email, role };
        state.loading = false;
        state.user = userProfile;
        state.token = token;
        state.role = role;
        state.isAuthenticated = true;
        state.error = null;
        localStorage.setItem('smartcampus_token', token);
        localStorage.setItem('smartcampus_user', JSON.stringify(userProfile));
      })
      .addCase(loginUser.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload || 'Échec de connexion';
      });
  },
});

export const { setCredentials, logout, clearError } = authSlice.actions;

export const getHomeRouteByRole = (role) => {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'ENSEIGNANT':
      return '/enseignant';
    case 'ETUDIANT':
      return '/etudiant';
    default:
      return '/login';
  }
};

export default authSlice.reducer;
