import axiosClient from '../api/axiosClient';

const extractData = (promise) => promise.then((response) => response.data);

export const getFilieres = () => extractData(axiosClient.get('/filieres'));

export const createFiliere = (data) => extractData(axiosClient.post('/filieres', data));

export const updateFiliere = (id, data) => extractData(axiosClient.put(`/filieres/${id}`, data));

export const deleteFiliere = (id) => axiosClient.delete(`/filieres/${id}`);

export const getSemestres = (filiereId) => {
  const params = filiereId ? { filiereId } : undefined;
  return extractData(axiosClient.get('/semestres', { params }));
};

export const createSemestre = (data) => extractData(axiosClient.post('/semestres', data));

export const updateSemestre = (id, data) => extractData(axiosClient.put(`/semestres/${id}`, data));

export const deleteSemestre = (id) => axiosClient.delete(`/semestres/${id}`);

export const getModules = ({ filiereId, semestreId } = {}) => {
  const params = {};
  if (filiereId) {
    params.filiereId = filiereId;
  }
  if (semestreId) {
    params.semestreId = semestreId;
  }
  return extractData(axiosClient.get('/modules', { params }));
};

export const createModule = (data) => extractData(axiosClient.post('/modules', data));

export const updateModule = (id, data) => extractData(axiosClient.put(`/modules/${id}`, data));

export const deleteModule = (id) => axiosClient.delete(`/modules/${id}`);

export const getEnseignants = () => extractData(axiosClient.get('/enseignants'));
