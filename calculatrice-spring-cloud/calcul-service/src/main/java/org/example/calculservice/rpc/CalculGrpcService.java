
package org.example.calculservice.rpc;

import com.exemple.calcul.grpc.CalculGrpc;
import com.exemple.calcul.grpc.CalculReponse;
import com.exemple.calcul.grpc.CalculRequest;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import org.example.calculservice.service.Calculatrice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class CalculGrpcService extends CalculGrpc.CalculImplBase {

    private final Calculatrice calculService;
    private final Environment env;

    @Value("${server.port}")
    private int port;

    public CalculGrpcService(Calculatrice calculService, Environment env) {
        this.calculService = calculService;
        this.env = env;
    }

    // Vérification de la limite des opérandes
    private void verifierLimite(int a, int b) {
        int max = env.getProperty(
                "calcul.max-operande",
                Integer.class,
                Integer.MAX_VALUE
        );

        if (Math.abs((long) a) > max || Math.abs((long) b) > max) {
            throw new IllegalArgumentException(
                    "Opérande hors limite (max " + max + ")"
            );
        }
    }

    // Méthode de calcul commune
    private double effectuerCalcul(String op, int a, int b) {
        verifierLimite(a, b);

        return switch (op) {
            case "somme" -> calculService.somme(a, b);
            case "soustraction" -> calculService.soustraction(a, b);
            case "produit" -> calculService.produit(a, b);
            case "division" -> calculService.division(a, b);
            default -> throw new IllegalArgumentException(
                    "Opérateur inconnu : " + op
            );
        };
    }

    // 1. Unary RPC : une requête, une réponse
    @Override
    public void calculer(
            CalculRequest request,
            StreamObserver<CalculReponse> responseObserver) {

        try {
            String op = request.getOperateur();
            int a = request.getA();
            int b = request.getB();

            double resultat = effectuerCalcul(op, a, b);

            System.out.println(
                    "[calcul-service:" + port + "] gRPC "
                            + op + " " + a + "," + b
            );

            CalculReponse reponse = CalculReponse.newBuilder()
                    .setOperateur(op)
                    .setA(a)
                    .setB(b)
                    .setResultat(resultat)
                    .setPort(port)
                    .build();

            responseObserver.onNext(reponse);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException | ArithmeticException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription("Erreur : " + e.getMessage())
                            .asRuntimeException()
            );
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Erreur interne du serveur")
                            .asRuntimeException()
            );
        }
    }

    // 2. Server Streaming : une requête, plusieurs réponses
    @Override
    public void table(
            CalculRequest request,
            StreamObserver<CalculReponse> responseObserver) {

        try {
            int a = request.getA();
            int b = request.getB();

            verifierLimite(a, b);

            if (b < 0) {
                throw new IllegalArgumentException(
                        "La borne de la table doit être positive"
                );
            }

            if (b > 1000) {
                throw new IllegalArgumentException(
                        "La taille de la table dépasse la limite autorisée"
                );
            }

            for (int i = 1; i <= b; i++) {

                double resultat = calculService.produit(a, i);

                CalculReponse reponse = CalculReponse.newBuilder()
                        .setOperateur("produit")
                        .setA(a)
                        .setB(i)
                        .setResultat(resultat)
                        .setPort(port)
                        .build();

                responseObserver.onNext(reponse);

                // Pause pour observer les réponses successives
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    responseObserver.onError(
                            Status.CANCELLED
                                    .withDescription("Flux interrompu")
                                    .asRuntimeException()
                    );
                    return;
                }
            }

            responseObserver.onCompleted();

        } catch (IllegalArgumentException | ArithmeticException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription(e.getMessage())
                            .asRuntimeException()
            );
        }
    }

    // 3. Client Streaming : plusieurs requêtes, une réponse
    @Override
    public StreamObserver<CalculRequest> somme(
            StreamObserver<CalculReponse> responseObserver) {

        return new StreamObserver<CalculRequest>() {

            private double total = 0;
            private int nombre = 0;
            private boolean termine = false;

            @Override
            public void onNext(CalculRequest request) {

                if (termine) {
                    return;
                }

                try {
                    verifierLimite(request.getA(), request.getB());

                    total += request.getA();
                    nombre++;

                    System.out.println(
                            "[calcul-service:" + port
                                    + "] Flux client : reçu "
                                    + request.getA()
                    );

                } catch (IllegalArgumentException e) {
                    termine = true;
                    responseObserver.onError(
                            Status.INVALID_ARGUMENT
                                    .withDescription(e.getMessage())
                                    .asRuntimeException()
                    );
                }
            }

            @Override
            public void onError(Throwable t) {
                termine = true;

                System.out.println(
                        "[calcul-service:" + port
                                + "] Flux client interrompu"
                );
            }

            @Override
            public void onCompleted() {

                if (termine) {
                    return;
                }

                responseObserver.onNext(
                        CalculReponse.newBuilder()
                                .setOperateur("somme")
                                .setA(nombre)
                                .setB(0)
                                .setResultat(total)
                                .setPort(port)
                                .build()
                );

                responseObserver.onCompleted();
                termine = true;
            }
        };
    }

    // 4. Bidirectional Streaming :
    // plusieurs requêtes, plusieurs réponses
    @Override
    public StreamObserver<CalculRequest> echange(
            StreamObserver<CalculReponse> responseObserver) {

        return new StreamObserver<CalculRequest>() {

            private boolean termine = false;

            @Override
            public void onNext(CalculRequest request) {

                if (termine) {
                    return;
                }

                try {
                    String op = request.getOperateur();
                    int a = request.getA();
                    int b = request.getB();

                    double resultat = effectuerCalcul(op, a, b);

                    System.out.println(
                            "[calcul-service:" + port
                                    + "] gRPC échange "
                                    + op + " " + a + "," + b
                    );

                    CalculReponse reponse = CalculReponse.newBuilder()
                            .setOperateur(op)
                            .setA(a)
                            .setB(b)
                            .setResultat(resultat)
                            .setPort(port)
                            .build();

                    responseObserver.onNext(reponse);

                } catch (IllegalArgumentException | ArithmeticException e) {

                    termine = true;

                    responseObserver.onError(
                            Status.INVALID_ARGUMENT
                                    .withDescription("Erreur : " + e.getMessage())
                                    .asRuntimeException()
                    );
                }
            }

            @Override
            public void onError(Throwable t) {
                termine = true;

                System.out.println(
                        "[calcul-service:" + port
                                + "] Échange interrompu par le client"
                );
            }

            @Override
            public void onCompleted() {

                if (!termine) {
                    responseObserver.onCompleted();
                    termine = true;
                }
            }
        };
    }
}
