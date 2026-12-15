<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>BiblioTech – Emprunts en cours</title>
    <style>.retard { background: #fde8e8; }</style>
</head>
<body>
    <h1>Emprunts en cours</h1>

    <c:if test="${not empty sessionScope.message}">
        <p style="background:#e6f4ea;padding:8px;border:1px solid #9c9;">
            <c:out value="${sessionScope.message}" />
        </p>
        <c:remove var="message" scope="session" />
    </c:if>

    <p><a href="<c:url value='/livres'/>">← Retour au catalogue</a></p>

    <c:choose>
        <c:when test="${empty emprunts}">
            <p>Aucun emprunt en cours.</p>
        </c:when>
        <c:otherwise>
            <table border="1" cellpadding="6">
                <tr>
                    <th>Livre</th>
                    <th>Étudiant</th>
                    <th>Emprunté le</th>
                    <th>Retour prévu</th>
                    <th>Statut</th>
                    <th>Pénalité</th>
                    <th>Action</th>
                </tr>
                <c:forEach items="${emprunts}" var="e">
                    <tr<c:if test="${e.enRetard}"> class="retard"</c:if>>
                        <td><c:out value="${e.livre.titre}" /></td>
                        <td><c:out value="${e.etudiant.nomComplet}" /></td>
                        <td><c:out value="${e.dateEmprunt}" /></td>
                        <td><c:out value="${e.dateRetourPrevue}" /></td>
                        <td>
                            <c:choose>
                                <c:when test="${e.enRetard}">En retard</c:when>
                                <c:otherwise>En cours</c:otherwise>
                            </c:choose>
                        </td>
                        <td><fmt:formatNumber value="${e.penalite}" minFractionDigits="2" maxFractionDigits="2" /> €</td>
                        <td>
                            <form method="post" action="<c:url value='/emprunts/${e.id}/retour'/>">
                                <button type="submit">Retour</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>