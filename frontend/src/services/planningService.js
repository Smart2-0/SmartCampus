import axiosClient from '../api/axiosClient';

const extractData = (promise) => promise.then((response) => response.data);

export const getPlanningConfiguration = () => extractData(axiosClient.get('/emplois-du-temps/configuration'));

export const getSemestreTimetable = (semestreId) =>
  extractData(axiosClient.get(`/emplois-du-temps/semestre/${semestreId}`));

export const generateTimetable = (semestreId, remplacer = false) =>
  extractData(axiosClient.post(`/emplois-du-temps/generer/${semestreId}`, null, { params: { remplacer } }));

export const createSeance = (data) => extractData(axiosClient.post('/seances', data));

export const updateSeance = (id, data) => extractData(axiosClient.put(`/seances/${id}`, data));

export const deleteSeance = (id) => axiosClient.delete(`/seances/${id}`);

/** SMAR-15 : emploi du temps de l'utilisateur connecte (enseignant ou etudiant). */
export const getMyTimetable = (role, userId, semestreId) => {
  const segment = role === 'ENSEIGNANT' ? 'enseignant' : 'etudiant';
  return extractData(axiosClient.get(`/emplois-du-temps/${segment}/${userId}`, { params: { semestreId } }));
};
