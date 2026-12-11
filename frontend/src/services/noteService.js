import axiosClient from '../api/axiosClient';

const extractData = (promise) => promise.then((response) => response.data);

/** SMAR-16 : modules dont l'utilisateur peut saisir les notes (les siens pour un enseignant, tous pour l'Admin). */
export const getGradableModules = () => extractData(axiosClient.get('/notes/modules'));

export const getGradeSheet = (moduleId) => extractData(axiosClient.get(`/notes/module/${moduleId}`));

export const saveNote = (data) => extractData(axiosClient.post('/notes', data));

export const deleteNote = (id) => axiosClient.delete(`/notes/${id}`);

/** SMAR-17 : délibération d'un semestre (Admin). */
export const getDeliberation = (semestreId) => extractData(axiosClient.get(`/deliberations/semestre/${semestreId}`));
