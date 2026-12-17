/**
 * Message lisible a partir d'une erreur Axios : message du backend, suivi du detail
 * des erreurs de champ (`validationErrors` du GlobalExceptionHandler) s'il y en a.
 */
export function apiErrorMessage(error, fallbackMessage = 'Une erreur est survenue.') {
  const data = error?.response?.data;
  const fieldErrors = data?.validationErrors;
  if (fieldErrors && typeof fieldErrors === 'object') {
    const details = Object.values(fieldErrors).join(' • ');
    if (details) {
      return `${data.message || 'Données invalides'} : ${details}`;
    }
  }
  return data?.message || error?.message || fallbackMessage;
}

export default apiErrorMessage;
