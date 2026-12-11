import axiosClient from '../api/axiosClient';

const extractData = (promise) => promise.then((response) => response.data);

/** SMAR-16 : modules dont l'utilisateur peut saisir les notes (les siens pour un enseignant, tous pour l'Admin). */
export const getGradableModules = () => extractData(axiosClient.get('/notes/modules'));

export const getGradeSheet = (moduleId) => extractData(axiosClient.get(`/notes/module/${moduleId}`));

export const saveNote = (data) => extractData(axiosClient.post('/notes', data));

export const deleteNote = (id) => axiosClient.delete(`/notes/${id}`);

/** SMAR-17 : délibération d'un semestre (Admin). */
export const getDeliberation = (semestreId) => extractData(axiosClient.get(`/deliberations/semestre/${semestreId}`));

/** SMAR-18 : télécharge le relevé de notes PDF de l'étudiant. */
export const downloadTranscript = async (etudiantId, cne) => {
  try {
    const response = await axiosClient.get(`/notes/releve/${etudiantId}/pdf`, { responseType: 'blob' });
    const url = URL.createObjectURL(response.data);
    const lien = document.createElement('a');
    lien.href = url;
    lien.download = `releve-notes-${String(cne ?? 'etudiant').replace(/[^A-Za-z0-9_-]/g, '_')}.pdf`;
    document.body.appendChild(lien);
    lien.click();
    lien.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  } catch (error) {
    // Avec responseType « blob », le message d'erreur JSON du backend arrive sous forme de Blob.
    if (error.response?.data instanceof Blob) {
      try {
        error.response.data = JSON.parse(await error.response.data.text());
      } catch {
        // corps non JSON : le message générique sera affiché
      }
    }
    throw error;
  }
};
