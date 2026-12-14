// "Ljudi koje možda poznaješ" (G3FR-369)

export const RECOMMENDATION_BASES = [
  { value: 'subjects', label: 'Zajednički predmeti' },
  { value: 'program', label: 'Isti studij' },
  { value: 'friends', label: 'Zajednički prijatelji' },
]

export async function getRecommendations(userId, basis = 'subjects', limit = 5) {
  let response
  try {
    response = await fetch(`/api/users/${userId}/recommendations?basis=${basis}&limit=${limit}`)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (!response.ok) {
    throw new Error(response.status >= 500 ? 'Server nije dostupan, pokušaj kasnije' : 'Preporuke se ne mogu učitati')
  }
  return response.json()
}
