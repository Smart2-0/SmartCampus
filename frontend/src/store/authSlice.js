import { createSlice } from '@reduxjs/toolkit';

const initialState = {
  user: null,
  token: localStorage.getItem('smartcampus_token') || null,
  role: localStorage.getItem('smartcampus_role') || null,
  isAuthenticated: Boolean(localStorage.getItem('smartcampus_token')),
};

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials(state, action) {
      const { user, token, role } = action.payload;
      state.user = user;
      state.token = token;
      state.role = role;
      state.isAuthenticated = true;
      localStorage.setItem('smartcampus_token', token);
      if (role) {
        localStorage.setItem('smartcampus_role', role);
      }
    },
    logout(state) {
      state.user = null;
      state.token = null;
      state.role = null;
      state.isAuthenticated = false;
      localStorage.removeItem('smartcampus_token');
      localStorage.removeItem('smartcampus_role');
    },
  },
});

export const { setCredentials, logout } = authSlice.actions;
export default authSlice.reducer;
